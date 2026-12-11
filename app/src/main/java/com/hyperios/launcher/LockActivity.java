package com.hyperios.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** HyperOS style lock screen page with its own clock and quick actions. */
public class LockActivity extends Activity implements GestureRoot.Listener {

    private GestureRoot root;
    private LinearLayout content;
    private TextView time, date, greeting, torchLabel;
    private View actions;
    private boolean torch;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            updateClock();
            ui.postDelayed(this, 15000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().setDecorFitsSystemWindows(false);
        WindowInsetsController ctl = getWindow().getDecorView().getWindowInsetsController();
        if (ctl != null) {
            ctl.hide(WindowInsets.Type.statusBars());
            ctl.hide(WindowInsets.Type.navigationBars());
            ctl.setSystemBarsBehavior(
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }

        root = new GestureRoot(this, this);
        root.upEnabled = true;
        root.downEnabled = false;
        root.edgeEnabled = false;
        root.horizontalEnabled = false;

        ImageView wall = new ImageView(this);
        wall.setScaleType(ImageView.ScaleType.CENTER_CROP);
        String key = Prefs.lockWallpaper(this);
        if ("same".equals(key)) key = Prefs.wallpaper(this);
        wall.setImageDrawable(Wallpaper.drawable(this, key));
        root.addView(wall, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View scrim = new View(this);
        scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] { 0x88000000, 0x33000000, 0xB3000000 }));
        root.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        content = Ui.vbox(this);
        content.setPadding(Ui.dp(this, 26), Ui.dp(this, 26), Ui.dp(this, 26), Ui.dp(this, 22));
        content.setGravity(Gravity.CENTER_HORIZONTAL);

        greeting = Ui.text(this, "", 17, 0xE6FFFFFF);
        content.addView(greeting, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        time = Ui.text(this, "", 96, Color.WHITE);
        time.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
        time.setLetterSpacing(-0.02f);
        time.setIncludeFontPadding(false);
        LinearLayout.LayoutParams timeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        timeLp.topMargin = Ui.dp(this, 6);
        content.addView(time, timeLp);

        date = Ui.text(this, "", 15, 0xE6FFFFFF);
        LinearLayout.LayoutParams dateLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dateLp.topMargin = Ui.dp(this, 8);
        content.addView(date, dateLp);

        content.addView(new View(this), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        actions = buildActions();
        content.addView(actions, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView hint = Ui.text(this, "Swipe up to unlock", 13, 0xCCFFFFFF);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, Ui.dp(this, 26), 0, 0);
        Ui.clickable(hint);
        hint.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { unlock(); }
        });
        content.addView(hint, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                content.setPadding(Ui.dp(LockActivity.this, 26), Ui.dp(LockActivity.this, 64),
                        Ui.dp(LockActivity.this, 26), Ui.dp(LockActivity.this, 26));
                return insets;
            }
        });
        setContentView(root);
        styleClock(Prefs.lockStyle(this));
        date.setVisibility(Prefs.lockDate(this) ? View.VISIBLE : View.GONE);
        actions.setVisibility(Prefs.lockActions(this) ? View.VISIBLE : View.GONE);
        ui.post(tick);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        ui.removeCallbacks(tick);
    }

    private void styleClock(String style) {
        if (Prefs.LOCK_STACK.equals(style)) {
            time.setTextSize(TypedValue.COMPLEX_UNIT_SP, 84);
            time.setGravity(Gravity.CENTER);
            time.setLines(2);
            date.setGravity(Gravity.CENTER);
            greeting.setGravity(Gravity.CENTER);
        } else if (Prefs.LOCK_MINIMAL.equals(style)) {
            time.setTextSize(TypedValue.COMPLEX_UNIT_SP, 52);
            time.setGravity(Gravity.CENTER);
            time.setLines(1);
            date.setGravity(Gravity.CENTER);
            greeting.setGravity(Gravity.CENTER);
        } else {
            time.setTextSize(TypedValue.COMPLEX_UNIT_SP, 96);
            time.setGravity(Gravity.START);
            time.setLines(1);
            date.setGravity(Gravity.START);
            greeting.setGravity(Gravity.START);
        }
        updateClock();
    }

    private View buildActions() {
        LinearLayout row = Ui.hbox(this);
        row.setGravity(Gravity.CENTER);
        row.addView(action("Torch", new Runnable() {
            @Override public void run() { toggleTorch(); }
        }), actionLp(true));
        row.addView(action("Camera", new Runnable() {
            @Override public void run() {
                try {
                    startActivity(new Intent("android.media.action.STILL_IMAGE_CAMERA")
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (Exception ignored) {
                }
            }
        }), actionLp(false));
        row.addView(action("Phone", new Runnable() {
            @Override public void run() {
                try {
                    startActivity(new Intent(Intent.ACTION_DIAL)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (Exception ignored) {
                }
            }
        }), actionLp(false));
        return row;
    }

    private LinearLayout.LayoutParams actionLp(boolean first) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = first ? 0 : Ui.dp(this, 12);
        lp.rightMargin = first ? Ui.dp(this, 12) : 0;
        return lp;
    }

    private View action(String label, final Runnable action) {
        LinearLayout col = Ui.vbox(this);
        col.setGravity(Gravity.CENTER);
        TextView circle = Ui.text(this, label.substring(0, 1), 20, Color.WHITE);
        circle.setGravity(Gravity.CENTER);
        circle.setBackground(Ui.bg(0x33FFFFFF, 30, this));
        col.addView(circle, new LinearLayout.LayoutParams(Ui.dp(this, 58), Ui.dp(this, 58)));
        TextView name = Ui.text(this, label, 12, 0xE6FFFFFF);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, Ui.dp(this, 8), 0, 0);
        col.addView(name);
        if ("Torch".equals(label)) torchLabel = name;
        col.setBackground(Ui.bg(0x00000000, 20, this));
        Ui.clickable(col);
        col.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        return col;
    }

    private void toggleTorch() {
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            String id = cm.getCameraIdList()[0];
            torch = !torch;
            cm.setTorchMode(id, torch);
            if (torchLabel != null) torchLabel.setText(torch ? "Torch on" : "Torch");
        } catch (Exception ex) {
            if (torchLabel != null) torchLabel.setText("No torch");
        }
    }

    private void updateClock() {
        Date now = new Date();
        String hh = new SimpleDateFormat("HH", Locale.getDefault()).format(now);
        String mm = new SimpleDateFormat("mm", Locale.getDefault()).format(now);
        String style = Prefs.lockStyle(this);
        if (Prefs.LOCK_STACK.equals(style)) {
            time.setText(hh + "\n" + mm);
        } else {
            time.setText(hh + ":" + mm);
        }
        if (date != null) {
            date.setText(new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now));
        }
        if (greeting != null) {
            String custom = Prefs.lockGreeting(this);
            if (TextUtils.isEmpty(custom)) {
                int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
                custom = h < 12 ? "Good morning" : h < 18 ? "Good afternoon" : "Good evening";
            }
            greeting.setText(custom);
        }
    }

    private void unlock() {
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override public void onSwipeUp() { unlock(); }

    @Override public void onSwipeDown() {}

    @Override public void onEdgeBack() { unlock(); }

    @Override public void onSwipeLeft() {}

    @Override public void onSwipeRight() {}

    @Override public void onDoubleTap() { unlock(); }

    @Override public void onBackPressed() { unlock(); }
}
