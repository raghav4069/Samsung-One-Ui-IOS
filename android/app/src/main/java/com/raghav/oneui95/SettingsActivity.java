package com.raghav.oneui95;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.res.ColorStateList;
import android.media.AudioManager;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * One UI-style Settings inside the launcher. A control is only a real control where Android 10
 * lets a normal app change that setting; everything else opens the official system screen.
 */
public class SettingsActivity extends Activity {
    private Palette p;
    private String page = "home";
    private int insetTop, insetBottom;
    private ScrollView scroll;

    private final BroadcastReceiver rx = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { if (page.equals("battery")) render(false); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        registerReceiver(rx, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        render(true);
    }

    @Override protected void onDestroy() { super.onDestroy(); try { unregisterReceiver(rx); } catch (Exception ignored) { } }
    @Override protected void onResume() { super.onResume(); if (p != null) render(false); }

    @Override public void onBackPressed() {
        if (!page.equals("home")) { go("home"); } else finish();
    }

    private void go(String pg) { page = pg; render(true); }

    // ------------------------------------------------------------ frame

    private void render(boolean animate) {
        p = Palette.of(this);
        int keepScroll = scroll != null ? scroll.getScrollY() : 0;
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(p.page);
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            insetTop = ins.getSystemWindowInsetTop();
            insetBottom = ins.getSystemWindowInsetBottom();
            v.setPadding(0, insetTop, 0, insetBottom);
            return ins.consumeSystemWindowInsets();
        });

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        // header
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(p.dp(12), p.dp(10), p.dp(20), p.dp(6));
        boolean home = page.equals("home");
        if (!home) {
            FrameLayout back = new FrameLayout(this);
            back.addView(Ui.icon(this, R.drawable.ic_back, p.text, 24), new FrameLayout.LayoutParams(p.dp(24), p.dp(24), Gravity.CENTER));
            back.setOnClickListener(v -> onBackPressed());
            Ui.press(back);
            head.addView(back, new LinearLayout.LayoutParams(p.dp(44), p.dp(44)));
        } else head.setPadding(p.dp(24), p.dp(26), p.dp(20), p.dp(6));
        head.addView(Ui.text(this, titleOf(page), home ? 34 : 22, p.text, true));
        col.addView(head, new LinearLayout.LayoutParams(-1, -2));

        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(p.dp(16), p.dp(8), p.dp(16), p.dp(28));
        buildPage(body);
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        root.requestApplyInsets();
        final int ks = keepScroll;
        if (!animate) scroll.post(() -> scroll.scrollTo(0, ks));
        if (animate) { body.setAlpha(0f); body.setTranslationX(p.dp(18)); body.animate().alpha(1f).translationX(0).setDuration(220).start(); }
    }

    private String titleOf(String pg) {
        switch (pg) {
            case "connections": return "Connections";
            case "display": return "Display & brightness";
            case "navigation": return "Navigation & panel";
            case "wallpaper": return "Wallpaper & themes";
            case "sound": return "Sound & vibration";
            case "notifications": return "Notifications";
            case "battery": return "Battery";
            case "apps": return "Applications";
            case "privacy": return "Privacy & permissions";
            case "about": return "About phone";
            default: return "Settings";
        }
    }

    // ------------------------------------------------------------ pages

    private void buildPage(LinearLayout b) {
        switch (page) {
            case "connections": pageConnections(b); break;
            case "display": pageDisplay(b); break;
            case "navigation": pageNavigation(b); break;
            case "wallpaper": pageWallpaper(b); break;
            case "sound": pageSound(b); break;
            case "notifications": pageNotifications(b); break;
            case "battery": pageBattery(b); break;
            case "apps": pageApps(b); break;
            case "privacy": pagePrivacy(b); break;
            case "about": pageAbout(b); break;
            default: pageHome(b);
        }
    }

    private void pageHome(LinearLayout b) {
        Battery bat = Battery.read(this);
        LinearLayout c = card(b);
        cat(c, R.drawable.ic_wifi, "Connections", "Wi-Fi · Bluetooth · Mobile network", "connections");
        cat(c, R.drawable.ic_brightness, "Display & brightness", p.dark ? "Dark mode on" : "Light mode", "display");
        cat(c, R.drawable.ic_home, "Navigation & panel", Prefs.appleNav(this) ? "Apple style · glass panel" : "Classic Android", "navigation");
        cat(c, R.drawable.ic_palette, "Wallpaper & themes", Palette.ACCENT_NAMES[Prefs.accent(this)] + " accent", "wallpaper");
        c = card(b);
        cat(c, R.drawable.ic_volume, "Sound & vibration", "Volume · system sound settings", "sound");
        cat(c, R.drawable.ic_bell, "Notifications", Sys.notificationAccess(this) ? "Access granted" : "Access off", "notifications");
        cat(c, R.drawable.ic_battery, "Battery", bat.summary(), "battery");
        c = card(b);
        cat(c, R.drawable.ic_apps, "Applications", AppRepository.get(this).all().size() + " apps", "apps");
        cat(c, R.drawable.ic_lock, "Privacy & permissions", "Launcher access · system privacy", "privacy");
        cat(c, R.drawable.ic_info, "About phone", Build.MANUFACTURER + " " + Build.MODEL, "about");
    }

    @android.annotation.SuppressLint("MissingPermission") // BLUETOOTH_ADMIN is declared; Android 12+ is handled via SecurityException
    private void pageConnections(LinearLayout b) {
        LinearLayout c = card(b);
        boolean wifiOn = false;
        try { wifiOn = ((WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE)).isWifiEnabled(); } catch (Exception ignored) { }
        row(c, R.drawable.ic_wifi, "Wi-Fi", (wifiOn ? "On" : "Off") + " · Android 10 apps can't switch Wi-Fi, opens the system panel",
                chevron(), v -> Sys.open(this, new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)));

        final BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
        if (bt == null) row(c, R.drawable.ic_bluetooth, "Bluetooth", "Not available on this device", null, null);
        else {
            Switch sw = sw(bt.isEnabled());
            sw.setOnCheckedChangeListener((v, on) -> {
                try { if (on) bt.enable(); else bt.disable(); }
                catch (SecurityException e) { Sys.open(this, Settings.ACTION_BLUETOOTH_SETTINGS); }
                v.postDelayed(() -> render(false), 700);
            });
            row(c, R.drawable.ic_bluetooth, "Bluetooth", bt.isEnabled() ? "On" : "Off", sw,
                    v -> Sys.open(this, Settings.ACTION_BLUETOOTH_SETTINGS));
        }
        row(c, R.drawable.ic_data, "Mobile network", "Opens the system screen", chevron(),
                v -> Sys.open(this, Settings.ACTION_DATA_ROAMING_SETTINGS));
        boolean air = Settings.Global.getInt(getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0) == 1;
        row(c, R.drawable.ic_airplane, "Airplane mode", (air ? "On" : "Off") + " · opens the system screen", chevron(),
                v -> Sys.open(this, Settings.ACTION_AIRPLANE_MODE_SETTINGS));
        row(c, R.drawable.ic_settings, "More connection settings", "NFC · Hotspot · VPN…", chevron(),
                v -> Sys.open(this, Settings.ACTION_WIRELESS_SETTINGS));
    }

    private void pageDisplay(LinearLayout b) {
        LinearLayout c = card(b);
        Switch dark = sw(p.dark);
        dark.setOnCheckedChangeListener((v, on) -> { Prefs.setMode(this, on ? 2 : 1); render(false); });
        row(c, R.drawable.ic_moon, "Dark mode", "Applies to the launcher interface", dark, null);

        // brightness
        boolean can = Sys.canWriteSettings(this);
        int br = 128;
        try { br = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS); } catch (Exception ignored) { }
        SeekBar sb = Ui.slider(this, p, 255, br, v -> {
            if (!Sys.canWriteSettings(this)) return;
            try {
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.max(10, v));
            } catch (Exception ignored) { }
        });
        if (!can) sb.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_UP) Sys.requestWriteSettings(this);
            return true;
        });
        sliderRow(c, R.drawable.ic_brightness, "Brightness", can ? null : "Tap to allow “Modify system settings”", sb);

        boolean rot = Settings.System.getInt(getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
        Switch rs = sw(rot);
        if (can) rs.setOnCheckedChangeListener((v, on) -> {
            try { Settings.System.putInt(getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, on ? 1 : 0); } catch (Exception ignored) { }
        });
        else rs.setEnabled(false);
        row(c, R.drawable.ic_rotate, "Auto-rotate", can ? "Real system setting" : "Needs “Modify system settings” — tap to allow", rs,
                can ? null : v -> Sys.requestWriteSettings(this));

        Switch hs = sw(Prefs.hideStatusBar(this));
        hs.setOnCheckedChangeListener((v, on) -> Prefs.setHideStatusBar(this, on));
        row(c, R.drawable.ic_home, "Hide status bar on home", "Immersive home. Android still lets you swipe the system bar back in", hs, null);

        row(card(b), R.drawable.ic_settings, "Samsung display settings", "Screen timeout · font · blue light filter", chevron(),
                v -> Sys.open(this, Settings.ACTION_DISPLAY_SETTINGS));
    }

    private void pageWallpaper(LinearLayout b) {
        LinearLayout c = card(b);
        row(c, R.drawable.ic_palette, "Change wallpaper", "Uses Android's wallpaper picker; the launcher shows it live", chevron(),
                v -> Sys.open(this, Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER), "Select wallpaper")));

        LinearLayout t = card(b);
        t.setPadding(p.dp(16), p.dp(14), p.dp(16), p.dp(16));
        t.addView(Ui.text(this, "Theme", 15, p.text, true));
        LinearLayout modes = new LinearLayout(this);
        modes.setPadding(0, p.dp(10), 0, p.dp(8));
        String[] names = {"System", "Light", "Dark"};
        for (int i = 0; i < 3; i++) {
            final int m = i;
            boolean sel = Prefs.mode(this) == i;
            TextView ch = Ui.text(this, names[i], 14, sel ? p.onAccent : p.text, true);
            ch.setGravity(Gravity.CENTER);
            ch.setBackground(sel ? p.accentFill(20) : p.fill(p.chip, 20));
            ch.setOnClickListener(v -> { Prefs.setMode(this, m); render(false); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, p.dp(40), 1f);
            lp.setMargins(p.dp(3), 0, p.dp(3), 0);
            modes.addView(ch, lp);
        }
        t.addView(modes);

        TextView at = Ui.text(this, "Accent", 15, p.text, true);
        at.setPadding(0, p.dp(14), 0, p.dp(10));
        t.addView(at);
        LinearLayout sw = new LinearLayout(this);
        for (int i = 0; i < Palette.ACCENTS.length; i++) {
            final int a = i;
            android.graphics.drawable.GradientDrawable g = (android.graphics.drawable.GradientDrawable) Ui.circle(Palette.ACCENTS[i]);
            boolean sel = Prefs.accent(this) == i;
            g.setStroke(p.dp(sel ? 3 : 1), sel ? p.text : p.divider);
            View f = new View(this);
            f.setBackground(g);
            f.setContentDescription(Palette.ACCENT_NAMES[i]);
            f.setOnClickListener(v -> { Prefs.setAccent(this, a); render(false); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(p.dp(40), p.dp(40));
            lp.setMargins(0, 0, p.dp(12), 0);
            sw.addView(f, lp);
        }
        t.addView(sw);
        TextView n = Ui.text(this, Palette.ACCENT_NAMES[Prefs.accent(this)], 12, p.text2, false);
        n.setPadding(0, p.dp(10), 0, 0);
        t.addView(n);
    }

    private void pageSound(LinearLayout b) {
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        LinearLayout c = card(b);
        int[][] streams = {{AudioManager.STREAM_MUSIC, R.drawable.ic_volume}, {AudioManager.STREAM_RING, R.drawable.ic_bell},
                {AudioManager.STREAM_ALARM, R.drawable.ic_info}};
        String[] names = {"Media", "Ringtone", "Alarm"};
        for (int i = 0; i < streams.length; i++) {
            final int st = streams[i][0];
            SeekBar sb = Ui.slider(this, p, am.getStreamMaxVolume(st), am.getStreamVolume(st), v -> {
                try { am.setStreamVolume(st, v, 0); } catch (SecurityException e) { Ui.toast(this, "Locked by Do Not Disturb"); }
            });
            sliderRow(c, streams[i][1], names[i], null, sb);
        }
        row(card(b), R.drawable.ic_volume, "System sound settings", "Ringtones · vibration · Dolby Atmos", chevron(),
                v -> Sys.open(this, Settings.ACTION_SOUND_SETTINGS));
    }

    private void pageNotifications(LinearLayout b) {
        boolean on = Sys.notificationAccess(this);
        LinearLayout c = card(b);
        row(c, R.drawable.ic_bell, "Notification access", on ? "On — the glass panel shows your notifications" : "Off — tap to turn on",
                chevron(), v -> Sys.requestNotificationAccess(this));
        row(c, R.drawable.ic_settings, "Launcher notification settings", "Channels for this app", chevron(), v ->
                Sys.open(this, new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())));
        TextView n = Ui.text(this, "Swipe down on the home screen to open notifications. Swipe a notification sideways to dismiss it, "
                + "or tap it to open the app.\n\nAndroid does not allow a launcher to disable the system notification shade, so Samsung's own "
                + "panel keeps working when you swipe from the very top edge. Hiding the status bar (Display) makes that less likely to trigger by accident.",
                13, p.text2, false);
        n.setPadding(p.dp(8), p.dp(14), p.dp(8), 0);
        n.setLineSpacing(p.dp(2), 1f);
        b.addView(n);
    }

    private void pageBattery(LinearLayout b) {
        Battery bat = Battery.read(this);
        LinearLayout hero = card(b);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(p.dp(16), p.dp(22), p.dp(16), p.dp(22));
        hero.addView(Ui.text(this, bat.level < 0 ? "—" : bat.level + "%", 52, p.text, false));
        TextView st = Ui.text(this, bat.status, 15, p.accent, true);
        st.setPadding(0, p.dp(6), 0, 0);
        hero.addView(st);
        LinearLayout c = card(b);
        row(c, R.drawable.ic_battery, "Power source", bat.plugged, null, null);
        row(c, R.drawable.ic_info, "Health", bat.health, null, null);
        row(c, R.drawable.ic_info, "Temperature", String.format(java.util.Locale.US, "%.1f °C", bat.tempC), null, null);
        row(c, R.drawable.ic_info, "Voltage", bat.voltageMv + " mV", null, null);
        LinearLayout a = card(b);
        row(a, R.drawable.ic_battery, "Battery usage", "Opens the system screen", chevron(), v -> Sys.open(this, Intent.ACTION_POWER_USAGE_SUMMARY));
        row(a, R.drawable.ic_battery, "Battery saver", "Opens the system screen", chevron(), v -> Sys.open(this, Settings.ACTION_BATTERY_SAVER_SETTINGS));
    }

    private void pageApps(LinearLayout b) {
        LinearLayout c = card(b);
        row(c, R.drawable.ic_apps, "Launchable apps", AppRepository.get(this).all().size() + " found by PackageManager", null, null);
        row(c, R.drawable.ic_settings, "Manage apps", "Storage · permissions · uninstall", chevron(),
                v -> Sys.open(this, Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));
        row(c, R.drawable.ic_settings, "Default apps", "Browser · phone · SMS", chevron(),
                v -> Sys.open(this, Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
        row(c, R.drawable.ic_home, "Home app", Sys.isDefaultHome(this) ? "One UI 9.5 Glass is your Home app" : "Not default yet — tap to choose",
                chevron(), v -> Sys.requestDefaultHome(this, 21));
        row(card(b), R.drawable.ic_check, "Run setup again", "Review permissions and appearance", chevron(), v -> {
            Prefs.setSetupDone(this, false);
            startActivity(new Intent(this, SetupActivity.class));
        });
    }

    private void pageNavigation(LinearLayout b) {
        LinearLayout t = card(b);
        t.setPadding(p.dp(16), p.dp(14), p.dp(16), p.dp(16));
        t.addView(Ui.text(this, "Navigation style", 15, p.text, true));
        LinearLayout modes = new LinearLayout(this);
        modes.setPadding(0, p.dp(10), 0, p.dp(8));
        String[] names = {"Apple (default)", "Classic"};
        for (int i = 0; i < names.length; i++) {
            final int m = i;
            boolean sel = Prefs.navStyle(this) == i;
            TextView ch = Ui.text(this, names[i], 14, sel ? p.onAccent : p.text, true);
            ch.setGravity(Gravity.CENTER);
            ch.setBackground(sel ? p.accentFill(20) : p.fill(p.chip, 20));
            ch.setOnClickListener(v -> { Prefs.setNavStyle(this, m); render(false); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, p.dp(40), 1f);
            lp.setMargins(p.dp(3), 0, p.dp(3), 0);
            modes.addView(ch, lp);
        }
        t.addView(modes);
        TextView d = Ui.text(this, Prefs.appleNav(this)
                ? "Glass home indicator at the bottom: swipe up to go home or open the app library. Swipe right from the left edge to go back. The Android navigation buttons are hidden on the home screen (swipe up from the very bottom edge to bring them back for a moment)."
                : "The usual Android navigation buttons stay visible on the home screen.", 12.5f, p.text2, false);
        d.setLineSpacing(p.dp(2), 1f);
        t.addView(d);

        LinearLayout c = card(b);
        Switch rs = sw(Prefs.replaceShade(this));
        rs.setOnCheckedChangeListener((v, on) -> Prefs.setReplaceShade(this, on));
        row(c, R.drawable.ic_bell, "Replace Samsung quick panel", "Pulling down the system panel opens the glass panel instead", rs, null);
        TextView n = Ui.text(this, "Android doesn't let a launcher switch the system panel off. When the Samsung panel opens over the home screen, "
                + "the launcher closes it right away and shows the glass panel. Swiping down anywhere on the home screen always opens the glass panel. "
                + "This relies on the EXPAND_STATUS_BAR permission and works on Android 10; newer Android versions may block it.", 12.5f, p.text2, false);
        n.setPadding(p.dp(8), p.dp(10), p.dp(8), 0);
        n.setLineSpacing(p.dp(2), 1f);
        b.addView(n);
    }

    private void pagePrivacy(LinearLayout b) {
        LinearLayout lk = card(b);
        int locked = AppLock.count(this);
        row(lk, R.drawable.ic_lock, "App lock PIN", AppLock.hasPin(this) ? "Tap to change your PIN" : "Not set — long-press an app, then “Lock app”", chevron(), v -> {
            Runnable create = () -> PinDialog.create(this, p, () -> { Ui.toast(this, "PIN saved"); render(false); });
            if (AppLock.hasPin(this)) PinDialog.verify(this, p, "Enter current PIN", create); else create.run();
        });
        row(lk, R.drawable.ic_unlock, "Locked apps", locked + (locked == 1 ? " app" : " apps") + (locked > 0 ? " · tap to unlock all" : ""), locked > 0 ? chevron() : null,
                locked > 0 ? v -> PinDialog.verify(this, p, "Unlock all apps", () -> { AppLock.unlockAll(this); render(false); }) : null);

        LinearLayout c = card(b);
        row(c, R.drawable.ic_home, "Default Home app", Sys.isDefaultHome(this) ? "Granted" : "Not granted", chevron(), v -> Sys.requestDefaultHome(this, 21));
        row(c, R.drawable.ic_bell, "Notification access", Sys.notificationAccess(this) ? "Granted" : "Not granted", chevron(), v -> Sys.requestNotificationAccess(this));
        row(c, R.drawable.ic_brightness, "Modify system settings", Sys.canWriteSettings(this) ? "Granted" : "Not granted", chevron(), v -> Sys.requestWriteSettings(this));
        LinearLayout d = card(b);
        row(d, R.drawable.ic_lock, "App permission manager", "This launcher's Android permissions", chevron(), v ->
                Sys.open(this, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
        row(d, R.drawable.ic_info, "Location settings", "System location controls", chevron(), v -> Sys.open(this, Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        row(d, R.drawable.ic_lock, "Lock screen & security", "Samsung's secure lock screen is unchanged", chevron(), v -> Sys.open(this, Settings.ACTION_SECURITY_SETTINGS));
        TextView n = Ui.text(this, "This launcher does not request Camera, Location, Contacts, Phone or Storage permissions.", 13, p.text2, false);
        n.setPadding(p.dp(8), p.dp(14), p.dp(8), 0);
        b.addView(n);
    }

    private void pageAbout(LinearLayout b) {
        LinearLayout c = card(b);
        row(c, R.drawable.ic_info, "Device", Build.MANUFACTURER.toUpperCase(java.util.Locale.ROOT) + " " + Build.MODEL, null, null);
        row(c, R.drawable.ic_info, "Android version", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")", null, null);
        row(c, R.drawable.ic_info, "Build number", Build.DISPLAY, null, null);
        row(c, R.drawable.ic_info, "Security patch", String.valueOf(Build.VERSION.SECURITY_PATCH), null, null);
        row(c, R.drawable.ic_info, "Kernel", String.valueOf(System.getProperty("os.version")), null, null);
        String ver = "";
        try { PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0); ver = pi.versionName; } catch (Exception ignored) { }
        row(c, R.drawable.ic_home, "Launcher", "One UI 9.5 Glass " + ver, null, null);
        row(card(b), R.drawable.ic_settings, "Full device information", "Opens the system screen", chevron(),
                v -> Sys.open(this, Settings.ACTION_DEVICE_INFO_SETTINGS));
    }

    // ------------------------------------------------------------ building blocks

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(p.fill(p.card, 24));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = p.dp(12);
        parent.addView(c, lp);
        return c;
    }

    private void divider(LinearLayout card) {
        if (card.getChildCount() == 0) return;
        View d = new View(this);
        d.setBackgroundColor(p.divider);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 1);
        lp.leftMargin = p.dp(70);
        card.addView(d, lp);
    }

    private View chevron() { return Ui.icon(this, R.drawable.ic_chevron, p.text2, 22); }

    private Switch sw(boolean checked) {
        Switch s = new Switch(this);
        s.setChecked(checked);
        int[][] states = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(states, new int[]{p.onAccent == 0xFFFFFFFF ? 0xFFFFFFFF : 0xFF101216, 0xFFFFFFFF}));
        s.setTrackTintList(new ColorStateList(states, new int[]{p.accent, p.dark ? 0x55FFFFFF : 0x33000000}));
        return s;
    }

    private void cat(LinearLayout card, int icon, String title, String sub, String target) {
        row(card, icon, title, sub, chevron(), v -> go(target));
    }

    private void row(LinearLayout card, int icon, String title, String sub, View trailing, View.OnClickListener click) {
        divider(card);
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(p.dp(16), p.dp(13), p.dp(14), p.dp(13));
        r.setMinimumHeight(p.dp(64));

        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(p.fill(p.accent, 12));
        badge.addView(Ui.icon(this, icon, p.onAccent, 20), new FrameLayout.LayoutParams(p.dp(20), p.dp(20), Gravity.CENTER));
        r.addView(badge, new LinearLayout.LayoutParams(p.dp(38), p.dp(38)));

        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Ui.text(this, title, 16, p.text, true));
        if (sub != null && !sub.isEmpty()) {
            TextView s = Ui.text(this, sub, 12.5f, p.text2, false);
            s.setPadding(0, p.dp(3), 0, 0);
            tx.addView(s);
        }
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.setMargins(p.dp(16), 0, p.dp(8), 0);
        r.addView(tx, tl);
        if (trailing != null) r.addView(trailing);
        if (click != null) { r.setOnClickListener(click); Ui.press(r); }
        card.addView(r, new LinearLayout.LayoutParams(-1, -2));
    }

    private void sliderRow(LinearLayout card, int icon, String title, String hint, SeekBar sb) {
        divider(card);
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(p.dp(16), p.dp(14), p.dp(16), p.dp(10));
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(p.fill(p.accent, 12));
        badge.addView(Ui.icon(this, icon, p.onAccent, 20), new FrameLayout.LayoutParams(p.dp(20), p.dp(20), Gravity.CENTER));
        top.addView(badge, new LinearLayout.LayoutParams(p.dp(38), p.dp(38)));
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Ui.text(this, title, 16, p.text, true));
        if (hint != null) { TextView h = Ui.text(this, hint, 12.5f, p.text2, false); h.setPadding(0, p.dp(3), 0, 0); tx.addView(h); }
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.leftMargin = p.dp(16);
        top.addView(tx, tl);
        r.addView(top);
        r.addView(sb, new LinearLayout.LayoutParams(-1, p.dp(36)));
        card.addView(r, new LinearLayout.LayoutParams(-1, -2));
    }
}
