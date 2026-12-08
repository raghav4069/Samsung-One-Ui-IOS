package com.raghav.oneui95;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;

/** Snapshot of the sticky battery broadcast. */
final class Battery {
    int level = -1;
    boolean charging;
    String plugged = "Not plugged in";
    String status = "Unknown";
    String health = "Unknown";
    float tempC;
    int voltageMv;

    static Battery read(Context c) {
        Battery b = new Battery();
        Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return b;
        int lv = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        b.level = (lv < 0 || sc <= 0) ? -1 : Math.round(lv * 100f / sc);
        int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        b.charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
        switch (st) {
            case BatteryManager.BATTERY_STATUS_CHARGING: b.status = "Charging"; break;
            case BatteryManager.BATTERY_STATUS_DISCHARGING: b.status = "Discharging"; break;
            case BatteryManager.BATTERY_STATUS_FULL: b.status = "Full"; break;
            case BatteryManager.BATTERY_STATUS_NOT_CHARGING: b.status = "Not charging"; break;
            default: b.status = "Unknown";
        }
        switch (i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
            case BatteryManager.BATTERY_PLUGGED_AC: b.plugged = "AC charger"; break;
            case BatteryManager.BATTERY_PLUGGED_USB: b.plugged = "USB"; break;
            case BatteryManager.BATTERY_PLUGGED_WIRELESS: b.plugged = "Wireless"; break;
            default: b.plugged = "Not plugged in";
        }
        switch (i.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)) {
            case BatteryManager.BATTERY_HEALTH_GOOD: b.health = "Good"; break;
            case BatteryManager.BATTERY_HEALTH_OVERHEAT: b.health = "Overheated"; break;
            case BatteryManager.BATTERY_HEALTH_DEAD: b.health = "Dead"; break;
            case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE: b.health = "Over voltage"; break;
            case BatteryManager.BATTERY_HEALTH_COLD: b.health = "Cold"; break;
            default: b.health = "Unknown";
        }
        b.tempC = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
        b.voltageMv = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
        return b;
    }

    String summary() {
        if (level < 0) return "Unavailable";
        return level + "%" + (charging ? " · " + status : "");
    }
}
