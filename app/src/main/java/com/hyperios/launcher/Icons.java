package com.hyperios.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.LruCache;

/** Draws every app icon in the iOS squircle shape (or circle / original). */
public final class Icons {

    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(300) {
        @Override protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private Icons() {}

    public static Bitmap load(Context c, Apps.Entry e, int px, String style) {
        String key = e.pkg + "/" + e.cls + "|" + px + "|" + style;
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        Bitmap out;
        try {
            Drawable d = c.getPackageManager()
                    .getActivityIcon(new ComponentName(e.pkg, e.cls));
            out = render(d, px, style);
        } catch (Exception ex) {
            out = blank(px, style);
        }
        if (out != null) CACHE.put(key, out);
        return out;
    }

    public static Bitmap render(Drawable d, int px, String style) {
        if (d == null) return blank(px, style);
        Bitmap full = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas fc = new Canvas(full);
        d.setBounds(0, 0, px, px);
        d.draw(fc);

        if (Prefs.STYLE_ORIGINAL.equals(style)) return full;

        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawBitmap(full, 0, 0, new Paint(Paint.FILTER_BITMAP_FLAG));

        Path mask = Prefs.STYLE_CIRCLE.equals(style) ? circle(px) : squircle(px);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.BLACK);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        c.drawPath(mask, p);
        return out;
    }

    public static Path squircle(float size) {
        // Superellipse (n = 5) is a close and smooth match to the iOS icon shape.
        Path path = new Path();
        float r = size / 2f;
        float n = 5f;
        int steps = 180;
        for (int i = 0; i <= steps; i++) {
            double t = 2.0 * Math.PI * i / steps;
            double ct = Math.cos(t), st = Math.sin(t);
            float x = (float) (r + r * Math.signum(ct) * Math.pow(Math.abs(ct), 2.0 / n));
            float y = (float) (r + r * Math.signum(st) * Math.pow(Math.abs(st), 2.0 / n));
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        path.close();
        return path;
    }

    public static Path circle(float size) {
        Path path = new Path();
        path.addOval(new RectF(0, 0, size, size), Path.Direction.CW);
        return path;
    }

    private static Bitmap blank(int px, String style) {
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFBDBDC4);
        c.drawPath(Prefs.STYLE_CIRCLE.equals(style) ? circle(px) : squircle(px), p);
        return out;
    }
}
