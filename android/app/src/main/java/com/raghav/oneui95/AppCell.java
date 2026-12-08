package com.raghav.oneui95;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Icon + label for one real app. Tap launches, long-press opens the app menu. */
final class AppCell extends LinearLayout {
    private final ImageView img;
    private final TextView label;
    private AppEntry entry;

    AppCell(Context c, AppHost host, int iconDp, boolean showLabel, int textColor, boolean shadow) {
        super(c);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = Ui.dp(c, 6);
        setPadding(pad, pad, pad, pad);

        img = new ImageView(c);
        int s = Ui.dp(c, iconDp);
        addView(img, new LayoutParams(s, s));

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
        setContentDescription(e.label);
    }
}
