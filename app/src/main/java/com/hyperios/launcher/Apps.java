package com.hyperios.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.net.Uri;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Loads, launches and remembers installed apps. */
public final class Apps {

    private static final int RECENT_MAX = 12;

    public static class Entry {
        public final String label;
        public final String pkg;
        public final String cls;
        public Bitmap icon;

        Entry(String label, String pkg, String cls) {
            this.label = label;
            this.pkg = pkg;
            this.cls = cls;
        }

        public String key() {
            return pkg + "/" + cls;
        }
    }

    public static List<Entry> load(Context c) {
        PackageManager pm = c.getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found = pm.queryIntentActivities(main, PackageManager.MATCH_ALL);
        List<Entry> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : found) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(c.getPackageName())) continue;
            String cls = ri.activityInfo.name;
            if (!seen.add(pkg + "/" + cls)) continue;
            CharSequence label = ri.loadLabel(pm);
            out.add(new Entry(label == null ? pkg : label.toString().trim(), pkg, cls));
        }
        Collections.sort(out, new Comparator<Entry>() {
            @Override public int compare(Entry a, Entry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        return out;
    }

    /** Removes the apps the user hid from the home screen and drawer. */
    public static List<Entry> visible(Context c, List<Entry> all) {
        Set<String> hidden = hidden(c);
        if (hidden.isEmpty()) return all;
        List<Entry> out = new ArrayList<>();
        for (Entry e : all) if (!hidden.contains(e.pkg)) out.add(e);
        return out;
    }

    /** Four apps for the dock: phone, messages, camera, browser, then any app. */
    public static List<Entry> quick(Context c, List<Entry> all) {
        List<Entry> out = new ArrayList<>();
        Intent[] roles = new Intent[] {
                new Intent(Intent.ACTION_DIAL),
                new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                new Intent("android.media.action.STILL_IMAGE_CAMERA"),
                new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
        };
        PackageManager pm = c.getPackageManager();
        for (Intent role : roles) {
            ResolveInfo ri = pm.resolveActivity(role, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri == null || ri.activityInfo == null) continue;
            for (Entry e : all) {
                if (e.pkg.equals(ri.activityInfo.packageName)) {
                    if (!contains(out, e)) out.add(e);
                    break;
                }
            }
            if (out.size() == 4) break;
        }
        for (Entry e : all) {
            if (out.size() == 4) break;
            if (!contains(out, e)) out.add(e);
        }
        return out;
    }

    private static boolean contains(List<Entry> list, Entry e) {
        for (Entry x : list) if (x.pkg.equals(e.pkg)) return true;
        return false;
    }

    public static boolean launch(Context c, Entry e) {
        Intent i = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(e.pkg, e.cls)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            c.startActivity(i);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    // ------------------------------------------------------------- recent apps

    /** Saves a launch, most recent first. */
    public static void record(Context c, Entry e) {
        List<String> keys = recordedKeys(c);
        keys.remove(e.key());
        keys.add(0, e.key());
        while (keys.size() > RECENT_MAX) keys.remove(keys.size() - 1);
        StringBuilder sb = new StringBuilder();
        for (String k : keys) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(k);
        }
        Prefs.get(c).edit().putString(Prefs.RECENT, sb.toString()).apply();
    }

    private static List<String> recordedKeys(Context c) {
        String raw = Prefs.get(c).getString(Prefs.RECENT, "");
        List<String> keys = new ArrayList<>();
        if (raw == null || raw.length() == 0) return keys;
        for (String line : raw.split("\n")) {
            if (line.trim().length() > 0) keys.add(line.trim());
        }
        return keys;
    }

    /** Apps in the order the user opened them. */
    public static List<Entry> recent(Context c, List<Entry> all) {
        List<Entry> out = new ArrayList<>();
        for (String key : recordedKeys(c)) {
            for (Entry e : all) {
                if (e.key().equals(key)) {
                    out.add(e);
                    break;
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------- hidden apps

    public static Set<String> hidden(Context c) {
        Set<String> set = Prefs.get(c).getStringSet(Prefs.HIDDEN, null);
        return set == null ? new HashSet<String>() : new HashSet<>(set);
    }

    public static void setHidden(Context c, String pkg, boolean hidden) {
        Set<String> set = hidden(c);
        if (hidden) set.add(pkg);
        else set.remove(pkg);
        Prefs.get(c).edit().putStringSet(Prefs.HIDDEN, set).apply();
    }
}
