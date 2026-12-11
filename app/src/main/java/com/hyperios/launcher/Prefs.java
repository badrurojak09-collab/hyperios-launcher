package com.hyperios.launcher;

import android.content.Context;
import android.content.SharedPreferences;

/** Small wrapper around SharedPreferences. */
public final class Prefs {
    private static final String FILE = "hyperios";

    public static final String ICON_STYLE = "icon_style";
    public static final String ICON_SIZE = "icon_size";
    public static final String WALLPAPER = "wallpaper";
    public static final String GRID_COLS = "grid_cols";
    public static final String GRID_ROWS = "grid_rows";
    public static final String GESTURE_UP = "gesture_up";
    public static final String GESTURE_DOWN = "gesture_down";
    public static final String GESTURE_EDGE = "gesture_edge";
    public static final String WIDGET_PAGE = "widget_page";
    public static final String RECENT = "recent_apps";
    public static final String HIDDEN = "hidden_packages";
    public static final String DARK = "dark";
    public static final String LABELS = "labels";
    public static final String LOCK_STYLE = "lock_style";
    public static final String LOCK_GREETING = "lock_greeting";
    public static final String LOCK_DATE = "lock_date";
    public static final String LOCK_ACTIONS = "lock_actions";
    public static final String LOCK_WALLPAPER = "lock_wallpaper";

    public static final String STYLE_IOS = "ios";
    public static final String STYLE_CIRCLE = "circle";
    public static final String STYLE_ORIGINAL = "original";

    public static final String LOCK_BIG = "big";
    public static final String LOCK_STACK = "stack";
    public static final String LOCK_MINIMAL = "minimal";

    private Prefs() {}

    public static SharedPreferences get(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String iconStyle(Context c) {
        return get(c).getString(ICON_STYLE, STYLE_IOS);
    }

    /** 0 small, 1 normal, 2 large. */
    public static int iconSize(Context c) {
        return get(c).getInt(ICON_SIZE, 1);
    }

    public static int iconSizeDp(Context c) {
        switch (iconSize(c)) {
            case 0: return 50;
            case 2: return 66;
            default: return 58;
        }
    }

    public static String wallpaper(Context c) {
        return get(c).getString(WALLPAPER, "aurora");
    }

    public static int cols(Context c) {
        return get(c).getInt(GRID_COLS, 4);
    }

    public static int rows(Context c) {
        return get(c).getInt(GRID_ROWS, 5);
    }

    public static boolean gestureUp(Context c) {
        return get(c).getBoolean(GESTURE_UP, true);
    }

    public static boolean gestureDown(Context c) {
        return get(c).getBoolean(GESTURE_DOWN, true);
    }

    public static boolean gestureEdge(Context c) {
        return get(c).getBoolean(GESTURE_EDGE, true);
    }

    public static boolean widgetPage(Context c) {
        return get(c).getBoolean(WIDGET_PAGE, true);
    }

    public static boolean dark(Context c) {
        return get(c).getBoolean(DARK, false);
    }

    public static boolean labels(Context c) {
        return get(c).getBoolean(LABELS, true);
    }

    public static String lockStyle(Context c) {
        return get(c).getString(LOCK_STYLE, LOCK_BIG);
    }

    /** Empty means a greeting that follows the time of day. */
    public static String lockGreeting(Context c) {
        String s = get(c).getString(LOCK_GREETING, "");
        return s == null ? "" : s;
    }

    public static boolean lockDate(Context c) {
        return get(c).getBoolean(LOCK_DATE, true);
    }

    public static boolean lockActions(Context c) {
        return get(c).getBoolean(LOCK_ACTIONS, true);
    }

    /** "same" follows the home wallpaper. */
    public static String lockWallpaper(Context c) {
        return get(c).getString(LOCK_WALLPAPER, "same");
    }

    /** String form of the icon settings, used to detect a change. */
    public static String signature(Context c) {
        return iconStyle(c) + "|" + iconSize(c) + "|" + labels(c) + "|"
                + widgetPage(c) + "|" + cols(c) + "x" + rows(c) + "|"
                + wallpaper(c) + "|" + gestureUp(c) + gestureDown(c) + gestureEdge(c);
    }
}
