package com.raghav.oneui95;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Icon + label for one real app. Tap launches, long-press opens the app menu. */
final class AppCell extends LinearLayout {
    private final ImageView img;
    private final FrameLayout badge;
    private final TextView label;
    private AppEntry entry;

    AppCell(Context c, AppHost host, int iconDp, boolean showLabel, int textColor, boolean shadow) {
        super(c);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = Ui.dp(c, 6);
        setPadding(pad, pad, pad, pad);

        FrameLayout box = new FrameLayout(c);
        img = new ImageView(c);
        int s = Ui.dp(c, iconDp);
        box.addView(img, new FrameLayout.LayoutParams(s, s));
        // small glass padlock shown on locked apps
        badge = new FrameLayout(c);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        bg.setColor(0xD9111827);
        bg.setStroke(Ui.dp(c, 1), 0x66FFFFFF);
        badge.setBackground(bg);
        int bs = Math.max(Ui.dp(c, 16), s * 3 / 10);
        badge.addView(Ui.icon(c, R.drawable.ic_lock, 0xFFFFFFFF, 10), new FrameLayout.LayoutParams(Ui.dp(c, 10), Ui.dp(c, 10), Gravity.CENTER));
        badge.setVisibility(GONE);
        box.addView(badge, new FrameLayout.LayoutParams(bs, bs, Gravity.BOTTOM | Gravity.END));
        addView(box, new LayoutParams(s, s));

        label = Ui.text(c, "", 11.5f, textColor, false);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(1);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if (shadow) label.setShadowLayer(Ui.dp(c, 3), 0, Ui.dp(c, 1), 0x99000000);
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(c, 6);
        if (showLabel) addView(label, lp);

        setClickable(true);
        Ui.press(this);
        setOnClickListener(v -> { if (entry != null) host.launch(entry, img); });
        setOnLongClickListener(v -> { if (entry != null) host.showMenu(entry, this); return true; });
    }

    void bind(AppEntry e) {
        entry = e;
        img.setImageDrawable(e.drawable(getResources()));
        label.setText(e.label);
        badge.setVisibility(AppLock.isLocked(getContext(), e.pkg) ? VISIBLE : GONE);
        setContentDescription(e.label);
    }
}
