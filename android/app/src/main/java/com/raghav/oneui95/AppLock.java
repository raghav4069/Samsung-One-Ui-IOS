package com.raghav.oneui95;

import android.content.Context;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.List;

/**
 * Launcher-level app lock. Locked apps ask for the 4-digit PIN whenever they are opened from this
 * launcher (home, dock, drawer, search, notification panel). The PIN is stored only as a salted SHA-256 hash.
 */
final class AppLock {
    private AppLock() {}

    private static final String K_LOCKED = "locked";
    private static final String K_PIN = "pin";

    static boolean isLocked(Context c, String pkg) { return Prefs.list(c, K_LOCKED).contains(pkg); }

    static int count(Context c) { return Prefs.list(c, K_LOCKED).size(); }

    static void setLocked(Context c, String pkg, boolean on) {
        List<String> l = Prefs.list(c, K_LOCKED);
        l.remove(pkg);
        if (on) l.add(pkg);
        Prefs.putList(c, K_LOCKED, l);
    }

    static void unlockAll(Context c) { Prefs.putList(c, K_LOCKED, new java.util.ArrayList<>()); }

    static boolean hasPin(Context c) {
        String s = Prefs.sp(c).getString(K_PIN, "");
        return s != null && s.contains(":");
    }

    static void setPin(Context c, String pin) {
        byte[] salt = new byte[8];
        new SecureRandom().nextBytes(salt);
        String saltHex = hex(salt);
        Prefs.sp(c).edit().putString(K_PIN, saltHex + ":" + hash(saltHex, pin)).apply();
    }

    static boolean check(Context c, String pin) {
        String s = Prefs.sp(c).getString(K_PIN, "");
        if (s == null || !s.contains(":")) return false;
        String[] parts = s.split(":", 2);
        return hash(parts[0], pin).equals(parts[1]);
    }

    private static String hash(String salt, String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return hex(md.digest((salt + pin).getBytes("UTF-8")));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
