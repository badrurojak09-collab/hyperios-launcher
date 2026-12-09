package com.hyperios.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Soft gradient wallpapers in the iOS style. */
public final class Wallpaper {

    public static final String[] NAMES = { "aurora", "sunset", "ocean", "mono", "system" };

    public static String label(String key) {
        switch (key) {
            case "sunset": return "Sunset";
            case "ocean": return "Ocean";
            case "mono": return "Mono";
            case "system": return "System wallpaper";
            default: return "Aurora";
        }
    }

    public static Drawable drawable(Context c, String key) {
        if ("system".equals(key)) {
            try {
                Drawable d = android.app.WallpaperManager.getInstance(c).getDrawable();
                if (d != null) return d;
            } catch (Exception ignored) {
            }
            key = "aurora";
        }
        return new Soft(c, key);
    }

    private static final class Soft extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String key;
        private int w, h;

        Soft(Context c, String key) {
            this.key = key;
        }

        private int[] colors() {
            switch (key) {
                case "sunset": return new int[] { 0xFFFF7E5F, 0xFFFEB47B, 0xFF6A3093 };
                case "ocean": return new int[] { 0xFF0F2027, 0xFF203A43, 0xFF2C5364 };
                case "mono": return new int[] { 0xFF2B2B2E, 0xFF141416, 0xFF000000 };
                default: return new int[] { 0xFF4E54C8, 0xFF8F94FB, 0xFF2B1B4D };
            }
        }

        @Override public void draw(Canvas canvas) {
            int[] c = colors();
            if (w == 0 || h == 0) {
                w = canvas.getWidth();
                h = canvas.getHeight();
                paint.setShader(new LinearGradient(0, 0, w, h, new int[] { c[0], c[1] },
                        null, Shader.TileMode.CLAMP));
            }
            canvas.drawRect(0, 0, w, h, paint);
            Paint blob = new Paint(Paint.ANTI_ALIAS_FLAG);
            blob.setShader(new RadialGradient(w * 0.82f, h * 0.16f, w * 0.75f,
                    new int[] { (c[2] & 0x00FFFFFF) | 0xCC000000, Color.TRANSPARENT },
                    new float[] { 0f, 1f }, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, blob);
            Paint top = new Paint(Paint.ANTI_ALIAS_FLAG);
            top.setShader(new RadialGradient(w * 0.12f, h * 0.06f, w * 0.6f,
                    new int[] { 0x55FFFFFF, Color.TRANSPARENT },
                    new float[] { 0f, 1f }, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, top);
        }

        @Override protected void onBoundsChange(android.graphics.Rect bounds) {
            w = 0;
            invalidateSelf();
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(android.graphics.ColorFilter cf) {}
        @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
    }
}
