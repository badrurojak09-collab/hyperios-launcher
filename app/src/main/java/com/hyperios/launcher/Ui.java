package com.hyperios.launcher;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** Helpers that build the One UI style settings widgets. */
public final class Ui {

    public static final int ACCENT = 0xFF2F6BFF;
    public static final int PAGE_LIGHT = 0xFFF1F1F5;
    public static final int CARD_LIGHT = 0xFFFFFFFF;
    public static final int PAGE_DARK = 0xFF000000;
    public static final int CARD_DARK = 0xFF1C1C1E;
    public static final int TEXT_LIGHT = 0xFF101014;
    public static final int TEXT_DARK = 0xFFFFFFFF;
    public static final int SUB_LIGHT = 0xFF8A8A90;
    public static final int SUB_DARK = 0xFF9B9BA1;

    private Ui() {}

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable bg(int color, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static TextView text(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        return t;
    }

    public static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout hbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static void margin(View v, int l, int t, int r, int b) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (!(lp instanceof ViewGroup.MarginLayoutParams)) return;
        ((ViewGroup.MarginLayoutParams) lp).setMargins(l, t, r, b);
        v.setLayoutParams(lp);
    }

    public static View spacer(Context c, int heightDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, heightDp)));
        return v;
    }

    public static TextView header(Context c, String title, boolean dark) {
        TextView t = text(c, title.toUpperCase(), 12.5f, dark ? SUB_DARK : SUB_LIGHT);
        t.setLetterSpacing(0.06f);
        t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        t.setPadding(dp(c, 14), dp(c, 18), dp(c, 14), dp(c, 8));
        return t;
    }

    public static LinearLayout card(Context c, boolean dark) {
        LinearLayout card = vbox(c);
        card.setBackground(bg(dark ? CARD_DARK : CARD_LIGHT, 26, c));
        card.setClipToOutline(true);
        card.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View v, android.graphics.Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(c, 26));
            }
        });
        return card;
    }

    /** One row: title, optional summary, optional trailing view. */
    public static LinearLayout row(Context c, String title, String summary, boolean dark, View trailing) {
        LinearLayout row = hbox(c);
        row.setPadding(dp(c, 18), dp(c, 13), dp(c, 16), dp(c, 13));
        row.setMinimumHeight(dp(c, 56));
        row.setBackground(ripple(dark ? 0x1AFFFFFF : 0x0D000000, 24, c));
        LinearLayout col = vbox(c);
        TextView t = text(c, title, 16, dark ? TEXT_DARK : TEXT_LIGHT);
        col.addView(t);
        if (summary != null && summary.length() > 0) {
            TextView s = text(c, summary, 12.5f, dark ? SUB_DARK : SUB_LIGHT);
            s.setPadding(0, dp(c, 2), 0, 0);
            col.addView(s);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(col, lp);
        if (trailing != null) {
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tp.leftMargin = dp(c, 12);
            row.addView(trailing, tp);
        }
        return row;
    }

    public static View chevron(Context c, boolean dark) {
        TextView t = text(c, "›", 24, dark ? 0xFF6E6E76 : 0xFFB8B8BE);
        t.setPadding(0, 0, dp(c, 4), dp(c, 2));
        return t;
    }

    public static TextView check(Context c, boolean selected) {
        TextView t = text(c, "✓", 20, selected ? ACCENT : Color.TRANSPARENT);
        t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        return t;
    }

    public static RippleDrawable ripple(int color, float radiusDp, Context c) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(c, radiusDp));
        return new RippleDrawable(ColorStateList.valueOf(color), null, mask);
    }

    public static void divider(Context c, LinearLayout card, boolean dark) {
        View v = new View(c);
        v.setBackgroundColor(dark ? 0xFF2C2C2E : 0xFFEDEDF1);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.7f)));
        lp.leftMargin = dp(c, 18);
        v.setLayoutParams(lp);
        card.addView(v);
    }

    public static Switch toggle(Context c, boolean on) {
        Switch s = new Switch(c);
        s.setChecked(on);
        s.setShowText(false);
        int[][] states = new int[][] { { android.R.attr.state_checked }, {} };
        s.setThumbTintList(new ColorStateList(states,
                new int[] { Color.WHITE, Color.WHITE }));
        s.setTrackTintList(new ColorStateList(states,
                new int[] { ACCENT, 0xFFD9D9DE }));
        return s;
    }

    public static void clickable(View v) {
        v.setClickable(true);
        v.setFocusable(true);
    }
}
