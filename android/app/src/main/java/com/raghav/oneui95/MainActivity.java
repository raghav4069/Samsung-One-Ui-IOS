package com.raghav.oneui95;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.HapticFeedbackConstants;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

import java.util.List;

/**
 * The HOME screen. Clean on purpose: clock, one status card, favourites, search and a dock.
 * Swipe up = app drawer, swipe down = Quick Panel + notifications.
 */
public class MainActivity extends Activity implements AppHost {
    private Palette p;
    private AppRepository repo;
    private FrameLayout root;
    private LinearLayout home;
    private LinearLayout favBox, dockBox;
    private TextView batteryTv, notifTv;
    private View batteryFill, batteryTrack;
    private DrawerView drawer;
    private PanelView panel;
    private GestureDetector gestures;
    private boolean swipeDone;
    private int insetTop, insetBottom;
    private boolean resumed;
    private int navBuilt;
    // Apple-style navigation
    private FrameLayout navZone;
    private View navPill, edgeZone;

    private final Runnable notifListener = this::updateNotifSummary;

    private final BroadcastReceiver rx = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_BATTERY_CHANGED.equals(a)) updateBattery();
            else repo.reload(); // package added / removed / changed
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = Palette.of(this);
        navBuilt = Prefs.navStyle(this);
        repo = AppRepository.get(this);
        applySystemUi();
        buildUi();

        repo.setListener(this::onAppsChanged);
        repo.reload();

        IntentFilter pk = new IntentFilter();
        pk.addAction(Intent.ACTION_PACKAGE_ADDED);
        pk.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pk.addAction(Intent.ACTION_PACKAGE_CHANGED);
        pk.addAction(Intent.ACTION_PACKAGE_REPLACED);
        pk.addDataScheme("package");
        registerReceiver(rx, pk);
        registerReceiver(rx, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));

        if (!Prefs.setupDone(this)) startActivity(new Intent(this, SetupActivity.class));
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        try { unregisterReceiver(rx); } catch (Exception ignored) { }
        repo.setListener(null);
    }

    @Override protected void onStart() {
        super.onStart();
        NotificationService.addListener(notifListener);
        updateNotifSummary();
        updateBattery();
    }

    @Override protected void onStop() {
        super.onStop();
        NotificationService.removeListener(notifListener);
        panel.closeNow();
    }

    @Override protected void onPause() {
        resumed = false;
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (navBuilt != Prefs.navStyle(this)) { recreate(); return; } // navigation style changed in Settings
        applySystemUi();
        updateNotifSummary();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // Home button pressed while we are already running: go back to the clean home screen.
        if (Intent.ACTION_MAIN.equals(intent.getAction())) {
            panel.closeNow();
            drawer.close();
        }
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) { applySystemUi(); return; }
        // Focus vanished while we are still on screen and no dialog of ours is up: that is what happens when
        // the Samsung notification shade is pulled down. Push it back up and show the glass panel instead.
        if (resumed && Prefs.replaceShade(this) && !GlassSheet.active()) root.postDelayed(this::swapSystemShade, 120);
    }

    private void swapSystemShade() {
        if (!resumed || hasWindowFocus() || GlassSheet.active()) return;
        if (Sys.collapseSystemShade(this)) {
            if (drawer.isOpen()) drawer.close();
            if (!panel.isOpen()) panel.open();
        }
    }

    @Override public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        if (Prefs.mode(this) == 0) recreate(); // follow system dark mode
    }

    @Override public void onBackPressed() {
        if (panel.isOpen()) panel.close();
        else if (drawer.isOpen()) drawer.back();
        // A launcher never "goes back" from home.
    }

    @Override public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) swipeDone = false;
        if (!drawer.isOpen() && !panel.isOpen()) gestures.onTouchEvent(ev);
        return super.dispatchTouchEvent(ev);
    }

    // ------------------------------------------------------------ system bars

    private void applySystemUi() {
        int f = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (Prefs.hideStatusBar(this)) f |= View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        // Apple navigation: no Android buttons on home, the glass home indicator takes over.
        if (Prefs.appleNav(this)) f |= View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        getWindow().getDecorView().setSystemUiVisibility(f);
        getWindow().setStatusBarColor(0);
        getWindow().setNavigationBarColor(0);
    }

    // ------------------------------------------------------------ UI

    private void buildUi() {
        root = new FrameLayout(this);
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            insetTop = ins.getSystemWindowInsetTop();
            insetBottom = ins.getSystemWindowInsetBottom();
            applyInsets();
            return ins.consumeSystemWindowInsets();
        });

        home = new LinearLayout(this);
        home.setOrientation(LinearLayout.VERTICAL);
        home.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(home, new FrameLayout.LayoutParams(-1, -1));

        // clock
        TextClock time = new TextClock(this);
        time.setFormat12Hour("h:mm");
        time.setFormat24Hour("HH:mm");
        time.setTextColor(0xFFFFFFFF);
        time.setTextSize(76);
        time.setIncludeFontPadding(false);
        time.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
        time.setShadowLayer(p.dp(8), 0, p.dp(2), 0x66000000);
        home.addView(time, new LinearLayout.LayoutParams(-2, -2));

        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEEE, d MMMM");
        date.setFormat24Hour("EEEE, d MMMM");
        date.setTextColor(0xFFFFFFFF);
        date.setTextSize(16);
        date.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        date.setShadowLayer(p.dp(5), 0, p.dp(1), 0x66000000);
        home.addView(date, new LinearLayout.LayoutParams(-2, -2));

        // status card (battery + notifications)
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(p.glass(26));
        card.setPadding(p.dp(18), p.dp(16), p.dp(18), p.dp(14));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.topMargin = p.dp(26);
        home.addView(card, cl);

        LinearLayout r1 = new LinearLayout(this);
        r1.setGravity(Gravity.CENTER_VERTICAL);
        r1.addView(Ui.icon(this, R.drawable.ic_battery, p.accent, 20));
        batteryTv = Ui.text(this, "", 15, p.text, true);
        batteryTv.setPadding(p.dp(10), 0, 0, 0);
        r1.addView(batteryTv);
        card.addView(r1);

        batteryTrack = new View(this);
        batteryTrack.setBackground(p.fill(p.chip, 3));
        FrameLayout bar = new FrameLayout(this);
        bar.addView(batteryTrack, new FrameLayout.LayoutParams(-1, p.dp(5)));
        batteryFill = new View(this);
        batteryFill.setBackground(p.accentFill(3));
        bar.addView(batteryFill, new FrameLayout.LayoutParams(0, p.dp(5)));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, p.dp(5));
        bl.topMargin = p.dp(10);
        card.addView(bar, bl);

        LinearLayout r2 = new LinearLayout(this);
        r2.setGravity(Gravity.CENTER_VERTICAL);
        r2.setPadding(0, p.dp(14), 0, 0);
        r2.addView(Ui.icon(this, R.drawable.ic_bell, p.accent, 20));
        notifTv = Ui.text(this, "Notifications", 15, p.text, true);
        notifTv.setPadding(p.dp(10), 0, 0, 0);
        r2.addView(notifTv, new LinearLayout.LayoutParams(0, -2, 1f));
        r2.addView(Ui.icon(this, R.drawable.ic_chevron, p.text2, 20));
        r2.setOnClickListener(v -> panel.open());
        Ui.press(r2);
        card.addView(r2);

        // spacer
        home.addView(new View(this), new LinearLayout.LayoutParams(0, 0, 1f));

        // favourites
        favBox = new LinearLayout(this);
        favBox.setOrientation(LinearLayout.VERTICAL);
        home.addView(favBox, new LinearLayout.LayoutParams(-1, -2));

        // search pill
        LinearLayout pill = new LinearLayout(this);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(p.glass(26));
        pill.setPadding(p.dp(18), 0, p.dp(18), 0);
        pill.addView(Ui.icon(this, R.drawable.ic_search, p.text2, 20));
        TextView ph = Ui.text(this, "Search apps", 15, p.text2, false);
        ph.setPadding(p.dp(10), 0, 0, 0);
        pill.addView(ph);
        pill.setOnClickListener(v -> drawer.open(true));
        Ui.press(pill);
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, p.dp(52));
        pl.topMargin = p.dp(14);
        home.addView(pill, pl);

        // dock
        dockBox = new LinearLayout(this);
        dockBox.setGravity(Gravity.CENTER);
        dockBox.setBackground(p.glass(32));
        dockBox.setPadding(p.dp(8), p.dp(8), p.dp(8), p.dp(8));
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, p.dp(80));
        dl.topMargin = p.dp(12);
        home.addView(dockBox, dl);

        // overlays
        drawer = new DrawerView(this, p, repo, this, this::overlayChanged);
        root.addView(drawer, new FrameLayout.LayoutParams(-1, -1));
        panel = new PanelView(this, p, this::overlayChanged);
        root.addView(panel, new FrameLayout.LayoutParams(-1, -1));

        gestures = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                if (swipeDone || e1 == null) return false;
                float vy = e2.getY() - e1.getY(), vx = e2.getX() - e1.getX();
                if (Math.abs(vy) > p.dp(52) && Math.abs(vy) > Math.abs(vx) * 1.4f) {
                    swipeDone = true;
                    if (vy < 0) drawer.open(false); else panel.open();
                    return true;
                }
                return false;
            }
        });

        if (Prefs.appleNav(this)) buildAppleNav();

        setContentView(root);
        applyInsets();
        root.requestApplyInsets();
    }

    // ------------------------------------------------------------ Apple navigation

    /** Glass home indicator (swipe up = home / app library) and a left-edge swipe that goes back. */
    private void buildAppleNav() {
        navZone = new FrameLayout(this);
        navPill = new View(this);
        navPill.setBackground(p.fill(0xE6FFFFFF, 3));
        navZone.addView(navPill, new FrameLayout.LayoutParams(p.dp(134), p.dp(5), Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM));
        navZone.setContentDescription("Home indicator. Swipe up to go home");
        navZone.setOnTouchListener(new View.OnTouchListener() {
            float y0; boolean fired;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        y0 = e.getRawY(); fired = false;
                        navPill.animate().scaleX(1.12f).setDuration(120).start();
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dy = y0 - e.getRawY();
                        navPill.setTranslationY(-Math.max(0, Math.min(dy, p.dp(24))) * 0.5f);
                        if (!fired && dy > p.dp(44)) { fired = true; v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); appleHomeSwipe(); }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        navPill.animate().translationY(0).scaleX(1f).setDuration(180).start();
                        return true;
                }
                return false;
            }
        });
        root.addView(navZone, new FrameLayout.LayoutParams(-1, p.dp(28), Gravity.BOTTOM));

        edgeZone = new View(this);
        edgeZone.setVisibility(View.GONE);
        edgeZone.setOnTouchListener(new View.OnTouchListener() {
            float x0; boolean fired;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: x0 = e.getRawX(); fired = false; return true;
                    case MotionEvent.ACTION_MOVE:
                        if (!fired && e.getRawX() - x0 > p.dp(64)) { fired = true; v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); onBackPressed(); }
                        return true;
                }
                return true;
            }
        });
        FrameLayout.LayoutParams el = new FrameLayout.LayoutParams(p.dp(18), -1, Gravity.START);
        el.topMargin = p.dp(90);
        el.bottomMargin = p.dp(60);
        root.addView(edgeZone, el);
    }

    /** Swipe up on the indicator: close whatever is open, otherwise open the app library. */
    private void appleHomeSwipe() {
        if (panel.isOpen() || drawer.isOpen()) { panel.close(); drawer.close(); }
        else drawer.open(false);
    }

    private void applyInsets() {
        boolean apple = Prefs.appleNav(this);
        home.setPadding(p.dp(20), insetTop + p.dp(28), p.dp(20), insetBottom + p.dp(apple ? 30 : 14));
        if (navZone != null) {
            FrameLayout.LayoutParams zl = (FrameLayout.LayoutParams) navZone.getLayoutParams();
            zl.height = insetBottom + p.dp(28);
            navZone.setLayoutParams(zl);
            FrameLayout.LayoutParams pl = (FrameLayout.LayoutParams) navPill.getLayoutParams();
            pl.bottomMargin = insetBottom + p.dp(8);
            navPill.setLayoutParams(pl);
        }
        drawer.setInsets(insetTop, insetBottom);
        panel.setInsets(insetTop, insetBottom);
    }

    /** Depth effect: home recedes while an overlay is open. */
    private void overlayChanged() {
        boolean any = drawer.isOpen() || panel.isOpen();
        if (navPill != null) navPill.setBackground(p.fill(any && !p.dark ? 0xB3000000 : 0xE6FFFFFF, 3));
        if (edgeZone != null) edgeZone.setVisibility(any ? View.VISIBLE : View.GONE);
        home.animate().alpha(any ? 0.0f : 1f).scaleX(any ? 0.94f : 1f).scaleY(any ? 0.94f : 1f).setDuration(260).start();
    }

    // ------------------------------------------------------------ data → UI

    private void onAppsChanged() {
        favBox.removeAllViews();
        dockBox.removeAllViews();

        List<AppEntry> favs = repo.favourites();
        if (favs.isEmpty()) {
            TextView hint = Ui.text(this, repo.isLoaded() && !repo.all().isEmpty()
                    ? "Long-press an app in the drawer to pin it here" : "", 13, 0xCCFFFFFF, false);
            hint.setGravity(Gravity.CENTER);
            hint.setShadowLayer(p.dp(3), 0, p.dp(1), 0x99000000);
            favBox.addView(hint, new LinearLayout.LayoutParams(-1, -2));
        } else {
            for (int i = 0; i < favs.size(); i += 4) {
                LinearLayout row = new LinearLayout(this);
                for (int j = i; j < i + 4; j++) {
                    if (j < favs.size()) {
                        AppCell cell = new AppCell(this, this, 54, true, 0xFFFFFFFF, true);
                        cell.bind(favs.get(j));
                        row.addView(cell, new LinearLayout.LayoutParams(0, -2, 1f));
                    } else row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
                }
                favBox.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
        }

        for (AppEntry e : repo.dockDefaults()) {
            AppCell cell = new AppCell(this, this, 50, false, 0xFFFFFFFF, false);
            cell.bind(e);
            dockBox.addView(cell, new LinearLayout.LayoutParams(0, -1, 1f));
        }
        // Drawer launcher button — always present so the drawer is reachable by tap as well as swipe.
        FrameLayout wrap = new FrameLayout(this);
        android.widget.ImageView ic = Ui.icon(this, R.drawable.ic_apps, p.text, 26);
        wrap.addView(ic, new FrameLayout.LayoutParams(p.dp(26), p.dp(26), Gravity.CENTER));
        wrap.setContentDescription("All apps");
        wrap.setOnClickListener(v -> drawer.open(false));
        Ui.press(wrap);
        dockBox.addView(wrap, new LinearLayout.LayoutParams(0, -1, 1f));

        drawer.onAppsChanged();
    }

    private void updateBattery() {
        if (batteryTv == null) return;
        Battery b = Battery.read(this);
        batteryTv.setText(b.level < 0 ? "Battery unavailable" : "Battery " + b.summary());
        final int pct = Math.max(0, b.level);
        batteryTrack.post(() -> {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) batteryFill.getLayoutParams();
            lp.width = batteryTrack.getWidth() * pct / 100;
            batteryFill.setLayoutParams(lp);
        });
    }

    private void updateNotifSummary() {
        if (notifTv == null) return;
        if (!Sys.notificationAccess(this)) { notifTv.setText("Turn on notifications"); return; }
        int n = NotificationService.visible().size();
        notifTv.setText(n == 0 ? "No new notifications" : n + (n == 1 ? " notification" : " notifications"));
    }

    // ------------------------------------------------------------ AppHost

    @Override public void launch(AppEntry e, View source) {
        if (AppLock.isLocked(this, e.pkg)) {
            PinDialog.verify(this, p, "Unlock " + e.label, () -> launchNow(e, source));
            return;
        }
        launchNow(e, source);
    }

    private void launchNow(AppEntry e, View source) {
        if (repo.launch(this, e, source)) {
            if (drawer.isOpen()) drawer.postDelayed(drawer::close, 350);
        }
    }

    /** Long-press menu — a frosted glass sheet with the app's quick actions. */
    @Override public void showMenu(AppEntry e, View source) {
        boolean fav = repo.isFav(e.key);
        boolean locked = AppLock.isLocked(this, e.pkg);
        GlassSheet s = new GlassSheet(this, p, false, insetBottom);
        s.header(e.drawable(getResources()), e.label, locked ? "App lock is on" : e.system ? "System app" : "Installed app");
        s.action(R.drawable.ic_apps, "Open", false, () -> launch(e, source));
        s.action(R.drawable.ic_home, fav ? "Remove from home" : "Pin to home", false, () -> {
            boolean ok = repo.toggleFav(e.key);
            if (!fav && !ok) Ui.toast(this, "Home is full (8 apps) — remove one first");
            onAppsChanged();
        });
        s.action(locked ? R.drawable.ic_unlock : R.drawable.ic_lock, locked ? "Unlock app" : "Lock app", false, () -> toggleLock(e, locked));
        s.action(R.drawable.ic_info, "App info", false, () ->
                Sys.open(this, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + e.pkg))));
        if (!e.system) s.action(R.drawable.ic_close, "Uninstall", true, () ->
                Sys.open(this, new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + e.pkg))));
        s.show();
    }

    private void toggleLock(AppEntry e, boolean locked) {
        if (locked) {
            PinDialog.verify(this, p, "Unlock " + e.label, () -> {
                AppLock.setLocked(this, e.pkg, false);
                onAppsChanged();
                Ui.toast(this, e.label + " unlocked");
            });
            return;
        }
        Runnable lock = () -> {
            AppLock.setLocked(this, e.pkg, true);
            onAppsChanged();
            Ui.toast(this, e.label + " is locked — it asks for your PIN");
        };
        if (AppLock.hasPin(this)) lock.run(); else PinDialog.create(this, p, lock);
    }
}
