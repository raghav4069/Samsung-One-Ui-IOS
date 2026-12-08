package com.raghav.oneui95;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Tiny wrapper around SharedPreferences. */
final class Prefs {
    private Prefs() {}

    static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("oneui95", Context.MODE_PRIVATE);
    }

    /** 0 = follow system, 1 = light, 2 = dark */
    static int mode(Context c) { return sp(c).getInt("mode", 0); }
    static void setMode(Context c, int v) { sp(c).edit().putInt("mode", v).apply(); }

    static int accent(Context c) { return sp(c).getInt("accent", 0); }
    static void setAccent(Context c, int v) { sp(c).edit().putInt("accent", v).apply(); }

    static boolean hideStatusBar(Context c) { return sp(c).getBoolean("hideStatus", false); }
    static void setHideStatusBar(Context c, boolean v) { sp(c).edit().putBoolean("hideStatus", v).apply(); }

    /** 0 = Apple style (default): home indicator, swipe up to go home, edge-swipe back. 1 = Classic Android. */
    static int navStyle(Context c) { return sp(c).getInt("navStyle", 0); }
    static void setNavStyle(Context c, int v) { sp(c).edit().putInt("navStyle", v).apply(); }
    static boolean appleNav(Context c) { return navStyle(c) == 0; }

    /** When on, pulling down the system (Samsung) panel is swapped for the glass panel. */
    static boolean replaceShade(Context c) { return sp(c).getBoolean("replaceShade", true); }
    static void setReplaceShade(Context c, boolean v) { sp(c).edit().putBoolean("replaceShade", v).apply(); }

    static boolean setupDone(Context c) { return sp(c).getBoolean("setupDone", false); }
    static void setSetupDone(Context c, boolean v) { sp(c).edit().putBoolean("setupDone", v).apply(); }

    static List<String> list(Context c, String key) {
        List<String> out = new ArrayList<>();
        String s = sp(c).getString(key, "");
        if (s == null || s.isEmpty()) return out;
        for (String part : s.split(";")) if (!part.isEmpty()) out.add(part);
        return out;
    }

    static void putList(Context c, String key, List<String> v) {
        StringBuilder sb = new StringBuilder();
        for (String s : v) { if (sb.length() > 0) sb.append(';'); sb.append(s); }
        sp(c).edit().putString(key, sb.toString()).apply();
    }
}
