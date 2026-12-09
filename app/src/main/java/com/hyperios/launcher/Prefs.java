package com.hyperios.launcher;

import android.content.Context;
import android.content.SharedPreferences;

/** Small wrapper around SharedPreferences. */
public final class Prefs {
    private static final String FILE = "hyperios";

    public static final String ICON_STYLE = "icon_style";
    public static final String WALLPAPER = "wallpaper";
    public static final String GRID_COLS = "grid_cols";
    public static final String GRID_ROWS = "grid_rows";
    public static final String GESTURE_UP = "gesture_up";
    public static final String GESTURE_DOWN = "gesture_down";
    public static final String GESTURE_EDGE = "gesture_edge";
    public static final String DARK = "dark";
    public static final String LABELS = "labels";

    public static final String STYLE_IOS = "ios";
    public static final String STYLE_CIRCLE = "circle";
    public static final String STYLE_ORIGINAL = "original";

    public static SharedPreferences get(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String iconStyle(Context c) {
        return get(c).getString(ICON_STYLE, STYLE_IOS);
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

    public static boolean dark(Context c) {
        return get(c).getBoolean(DARK, false);
    }

    public static boolean labels(Context c) {
        return get(c).getBoolean(LABELS, true);
    }
}
