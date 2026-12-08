package com.raghav.oneui95;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

/** Light/dark + accent colours and the frosted-glass drawables used everywhere. */
final class Palette {
    static final int[] ACCENTS = {0xFF3E91FF, 0xFF0A84FF, 0xFF5AC8FA, 0xFF5E7CE2, 0xFFFFFFFF};
    static final String[] ACCENT_NAMES = {"Samsung Blue", "Azure", "Sky", "Indigo", "White"};

    final Context ctx;
    final boolean dark;
    final int accent, onAccent, text, text2, page, card, divider, chip, scrim, glassA, glassB, stroke;

    private Palette(Context c) {
        ctx = c;
        int mode = Prefs.mode(c);
        if (mode == 2) dark = true;
        else if (mode == 1) dark = false;
        else dark = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;

        int idx = Math.max(0, Math.min(ACCENTS.length - 1, Prefs.accent(c)));
        int a = ACCENTS[idx];
        if (idx == ACCENTS.length - 1 && !dark) a = 0xFF1C1C1E; // "White" accent needs contrast on light theme
        accent = a;
        onAccent = luminance(a) > 0.6 ? 0xFF101216 : 0xFFFFFFFF;

        text = dark ? 0xFFFFFFFF : 0xFF14171C;
        text2 = dark ? 0xB3FFFFFF : 0x99141C2B;
        page = dark ? 0xFF0B0F17 : 0xFFF1F4F9;
        card = dark ? 0xFF171C26 : 0xFFFFFFFF;
        divider = dark ? 0x1FFFFFFF : 0x14000000;
        chip = dark ? 0x26FFFFFF : 0x14000000;
        scrim = dark ? 0x73000000 : 0x40FFFFFF;
        glassA = dark ? 0xC7222A3A : 0xE6FFFFFF;
        glassB = dark ? 0xC7121823 : 0xD9E9EEF7;
        stroke = dark ? 0x33FFFFFF : 0xB3FFFFFF;
    }

    static Palette of(Context c) { return new Palette(c); }

    static double luminance(int c) {
        return (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0;
    }

    int dp(float v) { return Math.round(v * ctx.getResources().getDisplayMetrics().density); }

    GradientDrawable fill(int color, float rDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(rDp));
        return g;
    }

    /** Frosted glass: translucent vertical gradient + hairline highlight. */
    GradientDrawable glass(float rDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{glassA, glassB});
        g.setCornerRadius(dp(rDp));
        g.setStroke(Math.max(1, dp(0.8f)), stroke);
        return g;
    }

    GradientDrawable glassCorners(float tl, float tr, float br, float bl) {
        GradientDrawable g = glass(0);
        float[] r = {dp(tl), dp(tl), dp(tr), dp(tr), dp(br), dp(br), dp(bl), dp(bl)};
        g.setCornerRadii(r);
        return g;
    }

    GradientDrawable accentFill(float rDp) { return fill(accent, rDp); }
}
