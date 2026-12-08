package com.raghav.oneui95;

import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Official Android API for reading/dismissing notifications. The user must enable
 * "Notification access" for the launcher; without it this stays empty (and the UI says so).
 */
public class NotificationService extends NotificationListenerService {
    private static NotificationService inst;
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static final Handler main = new Handler(Looper.getMainLooper());

    static void addListener(Runnable r) { if (!listeners.contains(r)) listeners.add(r); }
    static void removeListener(Runnable r) { listeners.remove(r); }

    private static void fire() {
        for (Runnable r : listeners) main.post(r);
    }

    static boolean connected() { return inst != null; }

    static List<StatusBarNotification> active() {
        List<StatusBarNotification> out = new ArrayList<>();
        NotificationService s = inst;
        if (s == null) return out;
        try {
            StatusBarNotification[] arr = s.getActiveNotifications();
            if (arr != null) for (StatusBarNotification n : arr) out.add(n);
        } catch (Exception ignored) { }
        return out;
    }

    /** Notifications worth showing: no group summaries, no empty ones, newest first. */
    static List<StatusBarNotification> visible() {
        List<StatusBarNotification> out = new ArrayList<>();
        for (StatusBarNotification n : active()) {
            android.app.Notification no = n.getNotification();
            if ((no.flags & android.app.Notification.FLAG_GROUP_SUMMARY) != 0) continue;
            CharSequence t = no.extras.getCharSequence(android.app.Notification.EXTRA_TITLE);
            CharSequence b = no.extras.getCharSequence(android.app.Notification.EXTRA_TEXT);
            if ((t == null || t.length() == 0) && (b == null || b.length() == 0)) continue;
            out.add(n);
        }
        java.util.Collections.sort(out, (a, b) -> Long.compare(b.getPostTime(), a.getPostTime()));
        return out;
    }

    static void dismiss(String key) {
        NotificationService s = inst;
        if (s != null) try { s.cancelNotification(key); } catch (Exception ignored) { }
    }

    static void dismissAll() {
        NotificationService s = inst;
        if (s != null) try { s.cancelAllNotifications(); } catch (Exception ignored) { }
    }

    @Override public void onListenerConnected() { inst = this; fire(); }
    @Override public void onListenerDisconnected() { if (inst == this) inst = null; fire(); }
    @Override public void onNotificationPosted(StatusBarNotification sbn) { fire(); }
    @Override public void onNotificationRemoved(StatusBarNotification sbn) { fire(); }
}
