package com.raghav.oneui95;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Glass PIN pad: verify the existing PIN or create a new one (enter twice). */
final class PinDialog {
    private PinDialog() {}

    private static final int LEN = 4;

    /** Asks for the saved PIN. {@code onOk} runs only when it is right. */
    static void verify(Activity a, Palette p, String title, Runnable onOk) {
        if (!AppLock.hasPin(a)) { onOk.run(); return; }
        show(a, p, title, "Enter your app lock PIN", false, onOk);
    }

    /** Creates (or replaces) the PIN. */
    static void create(Activity a, Palette p, Runnable onOk) {
        show(a, p, "Create app lock PIN", "Choose a 4-digit PIN", true, onOk);
    }

    private static void show(Activity a, Palette p, String title, String subtitle, boolean create, Runnable onOk) {
        final GlassSheet sheet = new GlassSheet(a, p, true, 0);
        LinearLayout card = sheet.card();
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(p.dp(16), p.dp(22), p.dp(16), p.dp(14));

        card.addView(Ui.icon(a, R.drawable.ic_lock, p.accent, 28));
        final TextView tt = Ui.text(a, title, 18, p.text, true);
        tt.setGravity(Gravity.CENTER);
        tt.setPadding(0, p.dp(10), 0, 0);
        card.addView(tt, new LinearLayout.LayoutParams(-2, -2));
        final TextView st = Ui.text(a, subtitle, 13, p.text2, false);
        st.setGravity(Gravity.CENTER);
        st.setPadding(0, p.dp(4), 0, p.dp(16));
        card.addView(st, new LinearLayout.LayoutParams(-2, -2));

        final LinearLayout dots = new LinearLayout(a);
        dots.setGravity(Gravity.CENTER);
        final View[] dv = new View[LEN];
        for (int i = 0; i < LEN; i++) {
            dv[i] = new View(a);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(p.dp(13), p.dp(13));
            lp.setMargins(p.dp(8), 0, p.dp(8), 0);
            dots.addView(dv[i], lp);
        }
        card.addView(dots, new LinearLayout.LayoutParams(-2, -2));

        final StringBuilder entered = new StringBuilder();
        final String[] first = {null};
        final Runnable paint = () -> {
            for (int i = 0; i < LEN; i++) {
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                if (i < entered.length()) g.setColor(p.text);
                else { g.setColor(0); g.setStroke(p.dp(1.5f), p.text2); }
                dv[i].setBackground(g);
            }
        };
        paint.run();

        final Runnable[] submit = new Runnable[1];
        submit[0] = () -> {
            String pin = entered.toString();
            entered.setLength(0);
            if (create) {
                if (first[0] == null) {
                    first[0] = pin;
                    tt.setText("Confirm PIN");
                    st.setText("Enter the same PIN again");
                } else if (first[0].equals(pin)) {
                    AppLock.setPin(a, pin);
                    sheet.dismiss();
                    onOk.run();
                    return;
                } else {
                    first[0] = null;
                    tt.setText("Create app lock PIN");
                    st.setText("PINs didn't match — start again");
                    shake(dots, p);
                }
            } else if (AppLock.check(a, pin)) {
                sheet.dismiss();
                onOk.run();
                return;
            } else {
                st.setText("Wrong PIN — try again");
                shake(dots, p);
            }
            paint.run();
        };

        String[][] rows = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"Cancel", "0", "Delete"}};
        for (String[] row : rows) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER);
            for (String k : row) {
                TextView b = Ui.text(a, k, k.length() == 1 ? 26 : 14, p.text, k.length() > 1);
                if (k.length() == 1) b.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
                b.setGravity(Gravity.CENTER);
                if (k.length() == 1) b.setBackground(p.fill(p.chip, 40));
                Ui.press(b);
                b.setOnClickListener(v -> {
                    if (k.equals("Cancel")) { sheet.dismiss(); return; }
                    if (k.equals("Delete")) {
                        if (entered.length() > 0) entered.setLength(entered.length() - 1);
                        paint.run();
                        return;
                    }
                    if (entered.length() >= LEN) return;
                    entered.append(k);
                    paint.run();
                    if (entered.length() == LEN) v.postDelayed(submit[0], 120);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(p.dp(68), p.dp(68));
                lp.setMargins(p.dp(8), p.dp(6), p.dp(8), p.dp(6));
                r.addView(b, lp);
            }
            card.addView(r, new LinearLayout.LayoutParams(-2, -2));
        }
        sheet.show();
    }

    private static void shake(View v, Palette p) {
        final float d = p.dp(10);
        v.animate().translationX(d).setDuration(50).withEndAction(() ->
                v.animate().translationX(-d).setDuration(70).withEndAction(() ->
                        v.animate().translationX(0).setDuration(50).start()).start()).start();
    }
}
