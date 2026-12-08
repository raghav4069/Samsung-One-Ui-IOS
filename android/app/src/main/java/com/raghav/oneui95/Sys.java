package com.raghav.oneui95;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

/** Wrappers around system settings screens and special-access checks. */
final class Sys {
    private Sys() {}

    /**
     * Pulls the system notification shade back up (needs the EXPAND_STATUS_BAR permission, declared in the manifest).
     * Reflection on a greylisted method — fine on Android 10, and it simply returns false where it is blocked.
     */
    static boolean collapseSystemShade(Context c) {
        try {
            Object sbm = c.getSystemService("statusbar");
            if (sbm == null) return false;
            Class.forName("android.app.StatusBarManager").getMethod("collapsePanels").invoke(sbm);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Opens a system screen; falls back to the main Settings app if this device lacks it. */
    static boolean open(Context c, Intent i) {
        try {
            if (!(c instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Exception e) {
            try {
                Intent s = new Intent(Settings.ACTION_SETTINGS);
                if (!(c instanceof Activity)) s.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(s);
                Ui.toast(c, "That screen isn't available on this device — opened Settings");
                return true;
            } catch (Exception e2) {
                Ui.toast(c, "Unable to open settings");
                return false;
            }
        }
    }

    static boolean open(Context c, String action) { return open(c, new Intent(action)); }

    static boolean canWriteSettings(Context c) { return Settings.System.canWrite(c); }

    static void requestWriteSettings(Context c) {
        open(c, new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + c.getPackageName())));
    }

    static boolean notificationAccess(Context c) {
        String flat = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        if (flat == null) return false;
        for (String s : flat.split(":")) {
            ComponentName cn = ComponentName.unflattenFromString(s);
            if (cn != null && cn.getPackageName().equals(c.getPackageName())) return true;
        }
        return false;
    }

    static void requestNotificationAccess(Context c) {
        open(c, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
    }

    static boolean isDefaultHome(Context c) {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo ri = c.getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
        return ri != null && ri.activityInfo != null && c.getPackageName().equals(ri.activityInfo.packageName);
    }

    /** Android 10+: the official role-request dialog. Older/odd devices: the Home settings screen. */
    static void requestDefaultHome(Activity a, int requestCode) {
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                RoleManager rm = a.getSystemService(RoleManager.class);
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    if (rm.isRoleHeld(RoleManager.ROLE_HOME)) return;
                    a.startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), requestCode);
                    return;
                }
            } catch (Exception ignored) { /* fall through to settings screen */ }
        }
        open(a, Settings.ACTION_HOME_SETTINGS);
    }
}
