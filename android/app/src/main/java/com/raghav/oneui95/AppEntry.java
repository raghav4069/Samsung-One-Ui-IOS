package com.raghav.oneui95;

import android.content.ComponentName;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.content.res.Resources;

/** One real launchable activity found through PackageManager. */
final class AppEntry {
    final String label;
    final String pkg;
    final ComponentName component;
    final String key;
    final Bitmap icon;
    final String category;
    final boolean system;

    AppEntry(String label, String pkg, ComponentName cn, Bitmap icon, String category, boolean system) {
        this.label = label;
        this.pkg = pkg;
        this.component = cn;
        this.key = cn.flattenToString();
        this.icon = icon;
        this.category = category;
        this.system = system;
    }

    BitmapDrawable drawable(Resources r) { return new BitmapDrawable(r, icon); }
}
