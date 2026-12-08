package com.raghav.oneui95;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * First-launch setup. Each permission is explained first, requested through the proper
 * Android flow, can be skipped, and the status shown is always read back from the system.
 */
public class SetupActivity extends Activity {
    private static final int RC_HOME = 11;
    private static final int STEPS = 5;
    private int step = 0;
    private Palette p;
    private int insetTop, insetBottom;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        render();
    }

    @Override protected void onResume() { super.onResume(); render(); } // re-read real permission state
    @Override protected void onActivityResult(int rc, int res, Intent d) { super.onActivityResult(rc, res, d); render(); }

    @Override public void onBackPressed() {
        if (step > 0) { step--; render(); } else finishSetup();
    }

    private void finishSetup() {
        Prefs.setSetupDone(this, true);
        finish();
    }

    // step definitions ---------------------------------------------------------
    private int iconFor(int s) { return new int[]{R.drawable.ic_home, R.drawable.ic_home, R.drawable.ic_bell, R.drawable.ic_brightness, R.drawable.ic_palette}[s]; }

    private String title(int s) {
        return new String[]{"Welcome to One UI 9.5 Glass", "Make it your Home app", "Show your notifications",
                "Brightness & rotation", "Choose your look"}[s];
    }

    private String body(int s) {
        switch (s) {
            case 0: return "A clean, frosted-glass home screen for your Galaxy.\n\nEvery permission here is optional and can be changed later in Settings. "
                    + "We do not ask for Camera, Location, Contacts, Phone or Storage — the launcher doesn't need them, and the flashlight works without Camera permission.";
            case 1: return "Android only lets you pick your Home app yourself. We'll open the official picker — choose “One UI 9.5 Glass” and tap “Always”. "
                    + "Your Samsung lock screen, emergency calling and security are not touched.";
            case 2: return "To show notifications in the glass panel, Android requires “Notification access”. "
                    + "They are only read on this phone to display and dismiss them — nothing is uploaded.";
            case 3: return "Lets the Quick Panel change screen brightness and auto-rotate. Android calls this “Modify system settings”. "
                    + "Without it, those two controls simply open the system permission screen.";
            default: return "Pick light or dark, and an accent colour. You can change this any time in Settings.";
        }
    }

    /** null = this step has no permission */
    private Boolean granted(int s) {
        switch (s) {
            case 1: return Sys.isDefaultHome(this);
            case 2: return Sys.notificationAccess(this);
            case 3: return Sys.canWriteSettings(this);
            default: return null;
        }
    }

    private void act(int s) {
        if (s == 1) Sys.requestDefaultHome(this, RC_HOME);
        else if (s == 2) Sys.requestNotificationAccess(this);
        else if (s == 3) Sys.requestWriteSettings(this);
    }

    // rendering ---------------------------------------------------------------
    private void render() {
        p = Palette.of(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{p.dark ? 0xFF10203F : 0xFFD6E8FF, p.page}));
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            insetTop = ins.getSystemWindowInsetTop();
            insetBottom = ins.getSystemWindowInsetBottom();
            v.setPadding(0, insetTop, 0, insetBottom);
            return ins.consumeSystemWindowInsets();
        });

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(p.dp(26), p.dp(24), p.dp(26), p.dp(22));

        // progress dots
        LinearLayout dots = new LinearLayout(this);
        dots.setGravity(Gravity.CENTER);
        for (int i = 0; i < STEPS; i++) {
            View d = new View(this);
            d.setBackground(p.fill(i == step ? p.accent : p.chip, 4));
            dots.addView(d, new LinearLayout.LayoutParams(p.dp(i == step ? 22 : 8), p.dp(8), 0));
            ((LinearLayout.LayoutParams) d.getLayoutParams()).setMargins(p.dp(3), 0, p.dp(3), 0);
        }
        col.addView(dots, new LinearLayout.LayoutParams(-1, p.dp(10)));

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setGravity(Gravity.CENTER_HORIZONTAL);
        mid.setPadding(0, p.dp(40), 0, p.dp(10));

        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(Ui.circle(p.accent));
        badge.addView(Ui.icon(this, iconFor(step), p.onAccent, 40),
                new FrameLayout.LayoutParams(p.dp(40), p.dp(40), Gravity.CENTER));
        mid.addView(badge, new LinearLayout.LayoutParams(p.dp(96), p.dp(96)));

        TextView t = Ui.text(this, title(step), 27, p.text, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, p.dp(26), 0, p.dp(12));
        mid.addView(t, new LinearLayout.LayoutParams(-1, -2));

        TextView bd = Ui.text(this, body(step), 15, p.text2, false);
        bd.setGravity(Gravity.CENTER);
        bd.setLineSpacing(p.dp(3), 1f);
        mid.addView(bd, new LinearLayout.LayoutParams(-1, -2));

        Boolean g = granted(step);
        if (g != null) {
            TextView chip = Ui.text(this, g ? "✓  Granted" : "Not granted yet", 13.5f, g ? p.onAccent : p.text, true);
            chip.setPadding(p.dp(16), p.dp(8), p.dp(16), p.dp(8));
            chip.setBackground(g ? p.accentFill(16) : p.fill(p.chip, 16));
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
            cl.topMargin = p.dp(22);
            mid.addView(chip, cl);
        }
        if (step == STEPS - 1) mid.addView(appearancePicker());

        sv.addView(mid, new ScrollView.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        // buttons
        boolean needsAction = g != null && !g;
        TextView primary = button(needsAction ? (step == 1 ? "Choose Home app" : "Open Android settings")
                : step == 0 ? "Get started" : step == STEPS - 1 ? "Finish" : "Continue", true);
        primary.setOnClickListener(v -> {
            if (needsAction) act(step); else next();
        });
        col.addView(primary, new LinearLayout.LayoutParams(-1, p.dp(54)));
        if (needsAction) {
            TextView skip = button("Skip for now", false);
            skip.setOnClickListener(v -> next());
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, p.dp(48));
            sl.topMargin = p.dp(8);
            col.addView(skip, sl);
        }

        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        root.requestApplyInsets();
        root.setAlpha(0f);
        root.animate().alpha(1f).setDuration(220).start();
    }

    private void next() {
        if (step >= STEPS - 1) finishSetup(); else { step++; render(); }
    }

    private TextView button(String label, boolean filled) {
        TextView b = Ui.text(this, label, 16, filled ? p.onAccent : p.text2, true);
        b.setGravity(Gravity.CENTER);
        if (filled) b.setBackground(p.accentFill(27));
        Ui.press(b);
        return b;
    }

    private View appearancePicker() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(0, p.dp(26), 0, 0);

        LinearLayout modes = new LinearLayout(this);
        String[] names = {"System", "Light", "Dark"};
        for (int i = 0; i < 3; i++) {
            final int m = i;
            boolean sel = Prefs.mode(this) == i;
            TextView c = Ui.text(this, names[i], 14, sel ? p.onAccent : p.text, true);
            c.setGravity(Gravity.CENTER);
            c.setBackground(sel ? p.accentFill(20) : p.fill(p.chip, 20));
            c.setOnClickListener(v -> { Prefs.setMode(this, m); render(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(p.dp(92), p.dp(40));
            lp.setMargins(p.dp(4), 0, p.dp(4), 0);
            modes.addView(c, lp);
        }
        box.addView(modes);

        LinearLayout sw = new LinearLayout(this);
        sw.setPadding(0, p.dp(22), 0, 0);
        for (int i = 0; i < Palette.ACCENTS.length; i++) {
            final int a = i;
            FrameLayout f = new FrameLayout(this);
            int col = Palette.ACCENTS[i];
            GradientDrawable g = (GradientDrawable) Ui.circle(col);
            boolean sel = Prefs.accent(this) == i;
            g.setStroke(p.dp(sel ? 3 : 1), sel ? p.text : p.divider);
            f.setBackground(g);
            f.setContentDescription(Palette.ACCENT_NAMES[i]);
            f.setOnClickListener(v -> { Prefs.setAccent(this, a); render(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(p.dp(42), p.dp(42));
            lp.setMargins(p.dp(6), 0, p.dp(6), 0);
            sw.addView(f, lp);
        }
        box.addView(sw);
        return box;
    }
}
