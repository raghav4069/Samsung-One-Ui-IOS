package com.raghav.oneui95;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Frosted-glass dialog used for the long-press app menu and the PIN pad.
 * A translucent card floats over a soft scrim; on Android 12+ the wallpaper behind is blurred as well.
 */
final class GlassSheet extends Dialog {
    private static int openCount;
    private static long lastChange;

    /** True while a glass dialog is up (or was a moment ago) — MainActivity uses it to ignore the focus change it causes. */
    static boolean active() { return openCount > 0 || SystemClock.uptimeMillis() - lastChange < 700; }

    private final Palette p;
    private final FrameLayout root;
    private final View scrim;
    private final LinearLayout card;
    private final boolean center;
    private final int bottomInset;

    GlassSheet(Activity a, Palette palette, boolean center, int bottomInset) {
        super(a, android.R.style.Theme_Translucent_NoTitleBar);
        this.p = palette;
        this.center = center;
        this.bottomInset = bottomInset;

        Window w = getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            if (Build.VERSION.SDK_INT >= 31) {
                w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                WindowManager.LayoutParams lp = w.getAttributes();
                lp.setBlurBehindRadius(36);
                w.setAttributes(lp);
            }
        }

        root = new FrameLayout(a);
        scrim = new View(a);
        scrim.setBackgroundColor(p.dark ? 0x66000000 : 0x40000000);
        scrim.setOnClickListener(v -> dismiss());
        root.addView(scrim, new FrameLayout.LayoutParams(-1, -1));

        card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(p.glass(30));
        card.setClickable(true);
        card.setPadding(p.dp(8), p.dp(8), p.dp(8), p.dp(8));
        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(-1, -2, center ? Gravity.CENTER : Gravity.BOTTOM);
        int side = p.dp(center ? 34 : 14);
        cl.setMargins(side, p.dp(24), side, center ? p.dp(24) : bottomInset + p.dp(22));
        root.addView(card, cl);
        setContentView(root);
        setCanceledOnTouchOutside(true);

        setOnDismissListener(d -> { openCount = Math.max(0, openCount - 1); lastChange = SystemClock.uptimeMillis(); });
    }

    LinearLayout card() { return card; }

    @Override public void show() {
        Window w = getWindow();
        openCount++;
        lastChange = SystemClock.uptimeMillis();
        if (w != null) w.setFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        super.show();
        if (w != null) {
            // keep the immersive launcher look instead of popping the navigation bar back in
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | (Prefs.appleNav(getContext()) ? View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY : 0));
            w.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        }
        scrim.setAlpha(0f);
        scrim.animate().alpha(1f).setDuration(200).start();
        card.setAlpha(0f);
        card.setScaleX(0.92f);
        card.setScaleY(0.92f);
        card.setTranslationY(center ? 0 : p.dp(40));
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0).setDuration(240)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
        lastChange = SystemClock.uptimeMillis();
    }

    // ------------------------------------------------------------ building blocks

    void header(Drawable icon, String title, String sub) {
        LinearLayout h = new LinearLayout(getContext());
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(p.dp(12), p.dp(10), p.dp(12), p.dp(12));
        ImageView iv = new ImageView(getContext());
        iv.setImageDrawable(icon);
        h.addView(iv, new LinearLayout.LayoutParams(p.dp(48), p.dp(48)));
        LinearLayout tx = new LinearLayout(getContext());
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.text(getContext(), title, 17, p.text, true);
        t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tx.addView(t);
        if (sub != null) {
            TextView s = Ui.text(getContext(), sub, 12.5f, p.text2, false);
            s.setPadding(0, p.dp(3), 0, 0);
            s.setMaxLines(1);
            s.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tx.addView(s);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.leftMargin = p.dp(14);
        h.addView(tx, lp);
        card.addView(h, new LinearLayout.LayoutParams(-1, -2));
    }

    /** One glass row. The sheet closes first, then the action runs. */
    void action(int iconRes, String label, boolean danger, Runnable run) {
        View div = new View(getContext());
        div.setBackgroundColor(p.divider);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, 1);
        dl.setMargins(p.dp(14), 0, p.dp(14), 0);
        card.addView(div, dl);

        int color = danger ? 0xFFFF453A : p.text;
        LinearLayout r = new LinearLayout(getContext());
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(p.dp(14), 0, p.dp(14), 0);
        r.addView(Ui.icon(getContext(), iconRes, danger ? color : p.accent, 22));
        TextView t = Ui.text(getContext(), label, 16, color, true);
        t.setPadding(p.dp(16), 0, 0, 0);
        r.addView(t);
        r.setOnClickListener(v -> { dismiss(); run.run(); });
        Ui.press(r);
        card.addView(r, new LinearLayout.LayoutParams(-1, p.dp(54)));
    }
}
