package com.raghav.oneui95;

import android.app.ActivityOptions;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Source of truth for the app drawer. Everything comes from PackageManager —
 * real labels, real icons, real launch components. Nothing is hard-coded.
 */
final class AppRepository {
    static final String[] CATEGORIES = {"Games", "Social", "Media", "Productivity", "Tools", "Other"};

    private static AppRepository inst;

    static synchronized AppRepository get(Context c) {
        if (inst == null) inst = new AppRepository(c.getApplicationContext());
        return inst;
    }

    private final Context ctx;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private volatile List<AppEntry> apps = Collections.emptyList();
    private final Map<String, AppEntry> byKey = new HashMap<>();
    private Runnable listener;
    private boolean loaded;

    private AppRepository(Context c) { ctx = c; }

    void setListener(Runnable r) { listener = r; }
    boolean isLoaded() { return loaded; }
    List<AppEntry> all() { return apps; }
    AppEntry byKey(String key) { return byKey.get(key); }

    void reload() {
        io.execute(() -> {
            List<AppEntry> list = scan();
            main.post(() -> {
                apps = list;
                byKey.clear();
                for (AppEntry e : list) byKey.put(e.key, e);
                loaded = true;
                if (listener != null) listener.run();
            });
        });
    }

    private List<AppEntry> scan() {
        PackageManager pm = ctx.getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found = pm.queryIntentActivities(i, 0);
        Map<String, AppEntry> out = new LinkedHashMap<>();
        for (ResolveInfo ri : found) {
            ActivityInfo ai = ri.activityInfo;
            if (ai == null || !ai.exported && !ai.packageName.equals(ctx.getPackageName())) continue;
            // Hide only the HOME activity itself; Settings (our other launcher activity) stays visible.
            if (ai.packageName.equals(ctx.getPackageName()) && ai.name.equals(MainActivity.class.getName())) continue;
            // Hidden apps are removed from this launcher's drawer; they remain installed.
            if (Prefs.list(ctx, "hidden").contains(ai.packageName)) continue;
            String label;
            try { label = ri.loadLabel(pm).toString(); } catch (Exception e) { label = ai.packageName; }
            Bitmap icon;
            try { icon = toBitmap(ri.loadIcon(pm), 144); }
            catch (Exception e) { icon = toBitmap(pm.getDefaultActivityIcon(), 144); }
            boolean system = (ai.applicationInfo.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
            AppEntry e = new AppEntry(label, ai.packageName, new android.content.ComponentName(ai.packageName, ai.name),
                    icon, categorize(ai.applicationInfo, system), system);
            out.put(e.key, e);
        }
        List<AppEntry> list = new ArrayList<>(out.values());
        Collections.sort(list, (a, b) -> a.label.compareToIgnoreCase(b.label));
        return list;
    }

    private static Bitmap toBitmap(Drawable d, int size) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        d.setBounds(0, 0, size, size);
        d.draw(c);
        return b;
    }

    private static String categorize(ApplicationInfo ai, boolean system) {
        switch (ai.category) {
            case ApplicationInfo.CATEGORY_GAME: return "Games";
            case ApplicationInfo.CATEGORY_SOCIAL: return "Social";
            case ApplicationInfo.CATEGORY_AUDIO:
            case ApplicationInfo.CATEGORY_VIDEO:
            case ApplicationInfo.CATEGORY_IMAGE: return "Media";
            case ApplicationInfo.CATEGORY_PRODUCTIVITY:
            case ApplicationInfo.CATEGORY_NEWS: return "Productivity";
            case ApplicationInfo.CATEGORY_MAPS:
            case ApplicationInfo.CATEGORY_ACCESSIBILITY: return "Tools";
            default: break;
        }
        String p = ai.packageName.toLowerCase(Locale.ROOT);
        if (p.contains("game")) return "Games";
        if (p.matches(".*(whatsapp|telegram|instagram|facebook|twitter|snapchat|messenger|discord|skype|linkedin).*")) return "Social";
        if (p.matches(".*(camera|gallery|music|video|photo|player|youtube|spotify|netflix|radio).*")) return "Media";
        if (p.matches(".*(office|docs|sheets|calendar|mail|email|notes|drive|memo|pdf|clock).*")) return "Productivity";
        return system ? "Tools" : "Other";
    }

    // ---- favourites & recents (persisted by component key) ----

    List<AppEntry> favourites() { return resolve(Prefs.list(ctx, "fav")); }
    boolean isFav(String key) { return Prefs.list(ctx, "fav").contains(key); }

    /** @return true if now a favourite, false if removed or the home grid is full. */
    boolean toggleFav(String key) {
        List<String> l = Prefs.list(ctx, "fav");
        boolean now;
        if (l.contains(key)) { l.remove(key); now = false; }
        else if (l.size() >= 8) { return false; }
        else { l.add(key); now = true; }
        Prefs.putList(ctx, "fav", l);
        return now;
    }

    List<AppEntry> recents() { return resolve(Prefs.list(ctx, "recent")); }

    private void addRecent(String key) {
        List<String> l = Prefs.list(ctx, "recent");
        l.remove(key);
        l.add(0, key);
        while (l.size() > 12) l.remove(l.size() - 1);
        Prefs.putList(ctx, "recent", l);
    }

    private List<AppEntry> resolve(List<String> keys) {
        List<AppEntry> out = new ArrayList<>();
        for (String k : keys) { AppEntry e = byKey.get(k); if (e != null) out.add(e); }
        return out;
    }

    /** Dock defaults come from the user's real default apps (dialer, messages, browser, camera). */
    List<AppEntry> dockDefaults() {
        PackageManager pm = ctx.getPackageManager();
        Intent[] intents = {
                new Intent(Intent.ACTION_DIAL),
                new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).addCategory(Intent.CATEGORY_BROWSABLE),
                new Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        };
        List<AppEntry> out = new ArrayList<>();
        for (Intent in : intents) {
            ResolveInfo ri = pm.resolveActivity(in, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri == null || ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals("android")) continue; // chooser, i.e. no default is set
            for (AppEntry e : apps) {
                if (e.pkg.equals(pkg) && !out.contains(e)) { out.add(e); break; }
            }
        }
        return out;
    }

    // ---- launching ----

    /** Launches the exact activity found by PackageManager. Reports failures honestly. */
    boolean launch(Context from, AppEntry e, View source) {
        PackageManager pm = ctx.getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(e.component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        Bundle opts = null;
        if (source != null && source.getWidth() > 0) {
            opts = ActivityOptions.makeScaleUpAnimation(source, 0, 0, source.getWidth(), source.getHeight()).toBundle();
        }
        try {
            from.startActivity(i, opts);
            addRecent(e.key);
            return true;
        } catch (ActivityNotFoundException | SecurityException ex) {
            // The component vanished or is not exported; try the package's own launch intent.
            Intent alt = pm.getLaunchIntentForPackage(e.pkg);
            if (alt != null) {
                try {
                    alt.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    from.startActivity(alt, opts);
                    addRecent(e.key);
                    return true;
                } catch (Exception ignored) { /* fall through */ }
            }
            Ui.toast(from, e.label + " can't be opened right now");
            reload();
            return false;
        }
    }
}
