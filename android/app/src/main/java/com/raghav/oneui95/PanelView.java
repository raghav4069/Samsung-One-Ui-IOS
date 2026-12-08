package com.raghav.oneui95;

import android.app.Activity;
import android.app.Notification;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextClock;
import android.widget.TextView;

import java.util.List;

/**
 * Glass Quick Panel + notification list.
 * Every tile either performs a real action through a public Android API, or opens the
 * official system screen when Android 10 does not let a normal app change that setting.
 */
final class PanelView extends FrameLayout {
    private final Palette p;
    private final Activity act;
    private final Runnable onState;
    private final View scrim;
    private final LinearLayout sheet;
    private final LinearLayout content;
    private final ScrollView scroll;
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean open;

    private final WifiManager wifi;
    private final BluetoothAdapter bt;
    private final ConnectivityManager conn;
    private final CameraManager cam;
    private final AudioManager audio;
    private String torchId;
    private boolean torchOn;

    private Tile tWifi, tBt, tData, tFlash, tAir, tRot, tBat, tDark;
    private SeekBar sbBright, sbMedia, sbRing;
    private TextView brightHint, batteryChip;
    private LinearLayout notifBox;
    private TextView clearAll;

    private final Runnable notifListener = this::rebuildNotifs;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { if (open) refreshStates(); }
    };

    private final CameraManager.TorchCallback torchCb = new CameraManager.TorchCallback() {
        @Override public void onTorchModeChanged(String id, boolean enabled) {
            if (id.equals(torchId)) { torchOn = enabled; if (open) refreshStates(); }
        }
    };

    PanelView(Activity a, Palette palette, Runnable onState) {
        super(a);
        this.act = a;
        this.p = palette;
        this.onState = onState;
        setVisibility(GONE);

        Context app = a.getApplicationContext();
        wifi = (WifiManager) app.getSystemService(Context.WIFI_SERVICE);
        bt = BluetoothAdapter.getDefaultAdapter();
        conn = (ConnectivityManager) a.getSystemService(Context.CONNECTIVITY_SERVICE);
        cam = (CameraManager) a.getSystemService(Context.CAMERA_SERVICE);
        audio = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
        findTorch();

        scrim = new View(a);
        scrim.setBackgroundColor(p.scrim);
        scrim.setOnClickListener(v -> close());
        addView(scrim, new LayoutParams(-1, -1));

        sheet = new LinearLayout(a);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(p.glassCorners(0, 0, 34, 34));
        sheet.setClickable(true);
        addView(sheet, new LayoutParams(-1, -1));

        scroll = new ScrollView(a);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(OVER_SCROLL_NEVER);
        content = new LinearLayout(a);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(p.dp(16), 0, p.dp(16), p.dp(8));
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        sheet.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        buildHeader();
        buildTiles();
        buildSliders();
        buildNotifSection();

        // handle: tap or swipe up to close
        FrameLayout handleBox = new FrameLayout(a);
        View bar = new View(a);
        bar.setBackground(p.fill(p.dark ? 0x66FFFFFF : 0x40000000, 3));
        handleBox.addView(bar, new LayoutParams(p.dp(44), p.dp(5), Gravity.CENTER));
        handleBox.setOnTouchListener(new View.OnTouchListener() {
            float y0; boolean fired;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: y0 = e.getRawY(); fired = false; break;
                    case MotionEvent.ACTION_MOVE:
                        if (!fired && y0 - e.getRawY() > p.dp(30)) { fired = true; close(); }
                        break;
                    case MotionEvent.ACTION_UP:
                        if (!fired && Math.abs(y0 - e.getRawY()) < p.dp(8)) close();
                        break;
                }
                return true;
            }
        });
        sheet.addView(handleBox, new LinearLayout.LayoutParams(-1, p.dp(30)));
    }

    // ------------------------------------------------------------ layout

    void setInsets(int top, int bottom) {
        content.setPadding(p.dp(16), top + p.dp(14), p.dp(16), p.dp(8));
        LayoutParams lp = (LayoutParams) sheet.getLayoutParams();
        lp.bottomMargin = bottom + p.dp(28);
        sheet.setLayoutParams(lp);
    }

    private void buildHeader() {
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout left = new LinearLayout(act);
        left.setOrientation(LinearLayout.VERTICAL);

        TextClock time = new TextClock(act);
        time.setFormat12Hour("h:mm");
        time.setFormat24Hour("HH:mm");
        time.setTextColor(p.text);
        time.setTextSize(34);
        time.setTypeface(android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL));
        left.addView(time);
        TextClock date = new TextClock(act);
        date.setFormat12Hour("EEEE, d MMMM");
        date.setFormat24Hour("EEEE, d MMMM");
        date.setTextColor(p.text2);
        date.setTextSize(13);
        left.addView(date);
        row.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));

        batteryChip = Ui.text(act, "", 13, p.text, true);
        batteryChip.setPadding(p.dp(12), p.dp(7), p.dp(12), p.dp(7));
        batteryChip.setBackground(p.fill(p.chip, 16));
        row.addView(batteryChip);
        content.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private void buildTiles() {
        tWifi = tile(R.drawable.ic_wifi, "Wi-Fi",
                v -> Sys.open(act, new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)),
                v -> Sys.open(act, Settings.ACTION_WIFI_SETTINGS));
        tBt = tile(R.drawable.ic_bluetooth, "Bluetooth", v -> toggleBluetooth(),
                v -> Sys.open(act, Settings.ACTION_BLUETOOTH_SETTINGS));
        tData = tile(R.drawable.ic_data, "Mobile data",
                v -> Sys.open(act, Settings.ACTION_DATA_ROAMING_SETTINGS),
                v -> Sys.open(act, Settings.ACTION_WIRELESS_SETTINGS));
        tFlash = tile(R.drawable.ic_flash, "Flashlight", v -> toggleTorch(), null);
        tAir = tile(R.drawable.ic_airplane, "Airplane",
                v -> Sys.open(act, Settings.ACTION_AIRPLANE_MODE_SETTINGS), null);
        tRot = tile(R.drawable.ic_rotate, "Auto-rotate", v -> toggleRotate(), null);
        tBat = tile(R.drawable.ic_battery, "Battery",
                v -> Sys.open(act, Intent.ACTION_POWER_USAGE_SUMMARY),
                v -> Sys.open(act, Settings.ACTION_BATTERY_SAVER_SETTINGS));
        tDark = tile(R.drawable.ic_moon, "Dark mode", v -> {
            Prefs.setMode(act, p.dark ? 1 : 2);
            act.recreate();
        }, null);

        Tile[][] rows = {{tWifi, tBt, tData, tFlash}, {tAir, tRot, tBat, tDark}};
        for (Tile[] r : rows) {
            LinearLayout row = new LinearLayout(act);
            for (Tile t : r) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, p.dp(88), 1f);
                lp.setMargins(p.dp(4), p.dp(4), p.dp(4), p.dp(4));
                row.addView(t.v, lp);
            }
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
            rl.topMargin = r == rows[0] ? p.dp(14) : 0;
            content.addView(row, rl);
        }

        LinearLayout btns = new LinearLayout(act);
        btns.addView(wideButton(R.drawable.ic_settings, "Android Settings",
                v -> Sys.open(act, Settings.ACTION_SETTINGS)), wide());
        btns.addView(wideButton(R.drawable.ic_palette, "Launcher settings",
                v -> act.startActivity(new Intent(act, SettingsActivity.class))), wide());
        content.addView(btns, new LinearLayout.LayoutParams(-1, -2));
    }

    private LinearLayout.LayoutParams wide() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, p.dp(48), 1f);
        lp.setMargins(p.dp(4), p.dp(6), p.dp(4), p.dp(6));
        return lp;
    }

    private View wideButton(int icon, String label, OnClickListener l) {
        LinearLayout b = new LinearLayout(act);
        b.setGravity(Gravity.CENTER);
        b.setBackground(p.fill(p.chip, 20));
        b.addView(Ui.icon(act, icon, p.text, 18));
        TextView t = Ui.text(act, label, 13, p.text, true);
        t.setPadding(p.dp(8), 0, 0, 0);
        b.addView(t);
        Ui.press(b);
        b.setOnClickListener(l);
        return b;
    }

    private void buildSliders() {
        int bright = 128;
        try { bright = Settings.System.getInt(act.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS); } catch (Exception ignored) { }

        sbBright = Ui.slider(act, p, 255, bright, v -> {
            if (!Sys.canWriteSettings(act)) return;
            try {
                Settings.System.putInt(act.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                Settings.System.putInt(act.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.max(10, v));
            } catch (Exception e) { Ui.toast(act, "Couldn't change brightness"); }
        });
        sbBright.setOnTouchListener((v, e) -> {
            if (Sys.canWriteSettings(act)) return false;
            if (e.getAction() == MotionEvent.ACTION_UP) Sys.requestWriteSettings(act);
            return true; // don't move a slider that would not change anything
        });
        content.addView(sliderRow(R.drawable.ic_brightness, sbBright), sliderLp());
        brightHint = Ui.text(act, "Tap the slider to allow brightness control", 11, p.text2, false);
        brightHint.setPadding(p.dp(52), 0, 0, 0);
        content.addView(brightHint);

        sbMedia = Ui.slider(act, p, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
                audio.getStreamVolume(AudioManager.STREAM_MUSIC),
                v -> audio.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0));
        content.addView(sliderRow(R.drawable.ic_volume, sbMedia), sliderLp());

        sbRing = Ui.slider(act, p, audio.getStreamMaxVolume(AudioManager.STREAM_RING),
                audio.getStreamVolume(AudioManager.STREAM_RING), v -> {
                    try { audio.setStreamVolume(AudioManager.STREAM_RING, v, 0); }
                    catch (SecurityException e) { Ui.toast(act, "Ringer is locked by Do Not Disturb"); }
                });
        content.addView(sliderRow(R.drawable.ic_bell, sbRing), sliderLp());
    }

    private LinearLayout.LayoutParams sliderLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, p.dp(44));
        lp.topMargin = p.dp(4);
        return lp;
    }

    private View sliderRow(int icon, SeekBar sb) {
        LinearLayout r = new LinearLayout(act);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackground(p.fill(p.chip, 22));
        r.setPadding(p.dp(14), 0, p.dp(10), 0);
        r.addView(Ui.icon(act, icon, p.text, 20));
        r.addView(sb, new LinearLayout.LayoutParams(0, -2, 1f));
        return r;
    }

    private void buildNotifSection() {
        LinearLayout head = new LinearLayout(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Ui.text(act, "Notifications", 17, p.text, true);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        clearAll = Ui.text(act, "Clear all", 13, p.accent, true);
        clearAll.setPadding(p.dp(12), p.dp(8), p.dp(4), p.dp(8));
        clearAll.setOnClickListener(v -> NotificationService.dismissAll());
        head.addView(clearAll);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-1, -2);
        hl.topMargin = p.dp(18);
        hl.bottomMargin = p.dp(6);
        content.addView(head, hl);

        notifBox = new LinearLayout(act);
        notifBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(notifBox, new LinearLayout.LayoutParams(-1, -2));
    }

    // ------------------------------------------------------------ tiles

    private final class Tile {
        final LinearLayout v;
        final ImageView ic;
        final TextView lb, sub;
        Tile(LinearLayout v, ImageView ic, TextView lb, TextView sub) { this.v = v; this.ic = ic; this.lb = lb; this.sub = sub; }

        void set(boolean on, String subText) {
            v.setBackground(on ? p.accentFill(22) : p.fill(p.chip, 22));
            int c = on ? p.onAccent : p.text;
            ic.setColorFilter(c);
            lb.setTextColor(c);
            sub.setTextColor(on ? (p.onAccent & 0x00FFFFFF) | 0xCC000000 : p.text2);
            sub.setText(subText);
        }
    }

    private Tile tile(int icon, String label, OnClickListener click, OnLongClickListener longClick) {
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER);
        v.setPadding(p.dp(4), p.dp(6), p.dp(4), p.dp(6));
        ImageView ic = Ui.icon(act, icon, p.text, 24);
        v.addView(ic);
        TextView lb = Ui.text(act, label, 12, p.text, true);
        lb.setGravity(Gravity.CENTER);
        lb.setSingleLine(true);
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(-2, -2);
        l1.topMargin = p.dp(8);
        v.addView(lb, l1);
        TextView sub = Ui.text(act, "", 10, p.text2, false);
        sub.setGravity(Gravity.CENTER);
        sub.setSingleLine(true);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(-2, -2);
        l2.topMargin = p.dp(2);
        v.addView(sub, l2);
        Ui.press(v);
        v.setOnClickListener(click);
        if (longClick != null) v.setOnLongClickListener(longClick);
        Tile t = new Tile(v, ic, lb, sub);
        t.set(false, "");
        return t;
    }

    // ------------------------------------------------------------ real actions

    private void findTorch() {
        try {
            for (String id : cam.getCameraIdList()) {
                CameraCharacteristics cc = cam.getCameraCharacteristics(id);
                Boolean flash = cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                if (flash != null && flash && facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    torchId = id;
                    return;
                }
            }
        } catch (Exception ignored) { }
    }

    private void toggleTorch() {
        if (torchId == null) { Ui.toast(act, "This device has no flashlight"); return; }
        try { cam.setTorchMode(torchId, !torchOn); }   // no CAMERA permission needed for torch
        catch (CameraAccessException | IllegalArgumentException e) { Ui.toast(act, "Flashlight is in use by another app"); }
    }

    @android.annotation.SuppressLint("MissingPermission") // BLUETOOTH_ADMIN is declared; Android 12+ is handled via SecurityException
    private void toggleBluetooth() {
        if (bt == null) { Ui.toast(act, "No Bluetooth on this device"); return; }
        try {
            if (bt.isEnabled()) bt.disable(); else bt.enable();
        } catch (SecurityException e) {
            Sys.open(act, Settings.ACTION_BLUETOOTH_SETTINGS);
        }
        main.postDelayed(this::refreshStates, 600);
    }

    private void toggleRotate() {
        if (!Sys.canWriteSettings(act)) { Sys.requestWriteSettings(act); return; }
        try {
            int cur = Settings.System.getInt(act.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0);
            Settings.System.putInt(act.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, cur == 1 ? 0 : 1);
        } catch (Exception e) { Ui.toast(act, "Couldn't change rotation"); }
        refreshStates();
    }

    // ------------------------------------------------------------ state

    void refreshStates() {
        boolean w = false;
        try { w = wifi != null && wifi.isWifiEnabled(); } catch (Exception ignored) { }
        tWifi.set(w, w ? "On · tap for panel" : "Off · tap for panel");

        if (bt == null) tBt.set(false, "Unavailable");
        else {
            int s = bt.getState();
            boolean on = s == BluetoothAdapter.STATE_ON || s == BluetoothAdapter.STATE_TURNING_ON;
            tBt.set(on, s == BluetoothAdapter.STATE_TURNING_ON ? "Turning on…"
                    : s == BluetoothAdapter.STATE_TURNING_OFF ? "Turning off…" : on ? "On" : "Off");
        }

        boolean cell = false;
        try {
            NetworkCapabilities nc = conn.getNetworkCapabilities(conn.getActiveNetwork());
            cell = nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
        } catch (Exception ignored) { }
        tData.set(cell, cell ? "In use · settings" : "Open settings");

        tFlash.set(torchOn, torchId == null ? "Unavailable" : torchOn ? "On" : "Off");

        boolean air = Settings.Global.getInt(act.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0) == 1;
        tAir.set(air, air ? "On · settings" : "Off · settings");

        boolean canWrite = Sys.canWriteSettings(act);
        boolean rot = Settings.System.getInt(act.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
        tRot.set(rot, canWrite ? (rot ? "Auto" : "Portrait") : "Needs permission");

        Battery b = Battery.read(act);
        tBat.set(b.charging, b.level >= 0 ? b.summary() : "—");
        batteryChip.setText(b.level >= 0 ? (b.charging ? "⚡ " : "") + b.level + "%" : "—");

        tDark.set(p.dark, "Launcher only");

        try {
            sbBright.setProgress(Settings.System.getInt(act.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS));
        } catch (Exception ignored) { }
        brightHint.setVisibility(canWrite ? GONE : VISIBLE);
        sbMedia.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        sbRing.setProgress(audio.getStreamVolume(AudioManager.STREAM_RING));
    }

    // ------------------------------------------------------------ notifications

    private void rebuildNotifs() {
        notifBox.removeAllViews();
        if (!Sys.notificationAccess(act)) {
            clearAll.setVisibility(GONE);
            LinearLayout card = new LinearLayout(act);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(p.dp(18), p.dp(16), p.dp(18), p.dp(16));
            card.setBackground(p.fill(p.chip, 22));
            card.addView(Ui.text(act, "Notification access is off", 15, p.text, true));
            TextView d = Ui.text(act, "Android requires your permission before a launcher can show notifications. "
                    + "Nothing leaves your phone.", 13, p.text2, false);
            d.setPadding(0, p.dp(6), 0, p.dp(12));
            card.addView(d);
            TextView b = Ui.text(act, "Turn on access", 14, p.onAccent, true);
            b.setGravity(Gravity.CENTER);
            b.setBackground(p.accentFill(20));
            b.setOnClickListener(v -> Sys.requestNotificationAccess(act));
            card.addView(b, new LinearLayout.LayoutParams(-1, p.dp(42)));
            notifBox.addView(card);
            return;
        }
        List<StatusBarNotification> list = NotificationService.visible();
        clearAll.setVisibility(list.isEmpty() ? GONE : VISIBLE);
        if (list.isEmpty()) {
            TextView t = Ui.text(act, NotificationService.connected() ? "No notifications" : "Connecting to notifications…",
                    14, p.text2, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, p.dp(26), 0, p.dp(26));
            notifBox.addView(t, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        for (StatusBarNotification sbn : list) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = p.dp(8);
            notifBox.addView(notifView(sbn), lp);
        }
    }

    private View notifView(StatusBarNotification sbn) {
        Notification n = sbn.getNotification();
        PackageManager pm = act.getPackageManager();
        String appName = sbn.getPackageName();
        android.graphics.drawable.Drawable appIcon = null;
        try {
            appName = pm.getApplicationLabel(pm.getApplicationInfo(sbn.getPackageName(), 0)).toString();
            appIcon = pm.getApplicationIcon(sbn.getPackageName());
        } catch (Exception ignored) { }
        CharSequence title = n.extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence body = n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        if (body == null || body.length() == 0) body = n.extras.getCharSequence(Notification.EXTRA_TEXT);
        if (AppLock.isLocked(act, sbn.getPackageName())) { // locked app: hide what the notification says
            title = "Locked app";
            body = "Unlock with your PIN to view";
        }

        LinearLayout item = new LinearLayout(act);
        item.setPadding(p.dp(14), p.dp(12), p.dp(14), p.dp(12));
        item.setBackground(p.fill(p.dark ? 0x33FFFFFF : 0xCCFFFFFF, 20));

        ImageView ic = new ImageView(act);
        if (appIcon != null) ic.setImageDrawable(appIcon);
        item.addView(ic, new LinearLayout.LayoutParams(p.dp(34), p.dp(34)));

        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f);
        cl.leftMargin = p.dp(12);
        item.addView(col, cl);

        String when = DateUtils.getRelativeTimeSpanString(sbn.getPostTime(), System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString();
        col.addView(Ui.text(act, appName + " · " + when + (sbn.isClearable() ? "" : " · ongoing"), 11, p.text2, false));
        if (title != null && title.length() > 0) {
            TextView tt = Ui.text(act, title, 14.5f, p.text, true);
            tt.setMaxLines(1);
            tt.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tt.setPadding(0, p.dp(3), 0, 0);
            col.addView(tt);
        }
        if (body != null && body.length() > 0) {
            TextView bt2 = Ui.text(act, body, 13, p.text2, false);
            bt2.setMaxLines(3);
            bt2.setEllipsize(android.text.TextUtils.TruncateAt.END);
            bt2.setPadding(0, p.dp(2), 0, 0);
            col.addView(bt2);
        }

        final int slop = ViewConfiguration.get(act).getScaledTouchSlop();
        item.setOnTouchListener(new View.OnTouchListener() {
            float x0, y0; boolean dragging;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: x0 = e.getRawX(); y0 = e.getRawY(); dragging = false; return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - x0, dy = e.getRawY() - y0;
                        if (!dragging && Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy)) {
                            dragging = true;
                            v.getParent().requestDisallowInterceptTouchEvent(true);
                        }
                        if (dragging && sbn.isClearable()) {
                            v.setTranslationX(dx);
                            v.setAlpha(1f - Math.min(1f, Math.abs(dx) / v.getWidth()));
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP: {
                        float dx = e.getRawX() - x0;
                        if (dragging) {
                            if (sbn.isClearable() && Math.abs(dx) > v.getWidth() * 0.4f) {
                                v.animate().translationX(Math.signum(dx) * v.getWidth()).alpha(0f).setDuration(160)
                                        .withEndAction(() -> NotificationService.dismiss(sbn.getKey())).start();
                            } else v.animate().translationX(0).alpha(1f).setDuration(160).start();
                        } else if (Math.abs(dx) < slop && Math.abs(e.getRawY() - y0) < slop) {
                            openNotification(sbn);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_CANCEL:
                        v.animate().translationX(0).alpha(1f).setDuration(160).start();
                        return true;
                }
                return false;
            }
        });
        return item;
    }

    private void openNotification(StatusBarNotification sbn) {
        if (AppLock.isLocked(act, sbn.getPackageName())) {
            PinDialog.verify(act, p, "Unlock app", () -> openNotificationNow(sbn));
            return;
        }
        openNotificationNow(sbn);
    }

    private void openNotificationNow(StatusBarNotification sbn) {
        PendingIntent pi = sbn.getNotification().contentIntent;
        if (pi == null) { Ui.toast(act, "This notification has no action"); return; }
        try {
            pi.send();
            if ((sbn.getNotification().flags & Notification.FLAG_AUTO_CANCEL) != 0) NotificationService.dismiss(sbn.getKey());
            closeNow();
        } catch (PendingIntent.CanceledException e) {
            Ui.toast(act, "That notification is no longer available");
        }
    }

    // ------------------------------------------------------------ open / close

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        IntentFilter f = new IntentFilter();
        f.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        f.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
        f.addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED);
        f.addAction(Intent.ACTION_BATTERY_CHANGED);
        f.addAction(ConnectivityManager.CONNECTIVITY_ACTION);
        act.registerReceiver(receiver, f);
        try { cam.registerTorchCallback(torchCb, main); } catch (Exception ignored) { }
        NotificationService.addListener(notifListener);
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        try { act.unregisterReceiver(receiver); } catch (Exception ignored) { }
        try { cam.unregisterTorchCallback(torchCb); } catch (Exception ignored) { }
        NotificationService.removeListener(notifListener);
    }

    boolean isOpen() { return open; }

    void open() {
        if (open) return;
        open = true;
        refreshStates();
        rebuildNotifs();
        scroll.scrollTo(0, 0);
        setVisibility(VISIBLE);
        int h = getHeight() > 0 ? getHeight() : getResources().getDisplayMetrics().heightPixels;
        sheet.setTranslationY(-h);
        scrim.setAlpha(0f);
        sheet.animate().translationY(0).setDuration(340).setInterpolator(new DecelerateInterpolator(1.8f)).start();
        scrim.animate().alpha(1f).setDuration(260).start();
        onState.run();
    }

    void close() {
        if (!open) return;
        open = false;
        int h = getHeight() > 0 ? getHeight() : getResources().getDisplayMetrics().heightPixels;
        sheet.animate().translationY(-h).setDuration(250).setInterpolator(new DecelerateInterpolator()).start();
        scrim.animate().alpha(0f).setDuration(220).withEndAction(() -> { if (!open) setVisibility(GONE); }).start();
        onState.run();
    }

    void closeNow() {
        if (!open && getVisibility() == GONE) return;
        open = false;
        sheet.animate().cancel();
        scrim.animate().cancel();
        setVisibility(GONE);
        onState.run();
    }
}
