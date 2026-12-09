package com.hyperios.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Home screen: iOS icons, One UI settings, HyperOS gestures. */
public class HomeActivity extends Activity implements GestureRoot.Listener {

    private GestureRoot root;
    private LinearLayout content;
    private GridLayout grid;
    private LinearLayout dock;
    private FrameLayout drawer;
    private GridLayout drawerGrid;
    private EditText search;
    private TextView clock, date;

    private final List<Apps.Entry> apps = new ArrayList<>();
    private final List<Apps.Entry> shown = new ArrayList<>();
    private final ExecutorService pool = Executors.newFixedThreadPool(2);
    private final Handler ui = new Handler(Looper.getMainLooper());
    private int iconPx;
    private String style;
    private boolean labels;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            updateClock();
            ui.postDelayed(this, 15000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        style = Prefs.iconStyle(this);
        labels = Prefs.labels(this);
        iconPx = Ui.dp(this, 58);

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        // getDecorView() installs the decor view. Without it getInsetsController() crashes.
        WindowInsetsController ctl = getWindow().getDecorView().getWindowInsetsController();
        if (ctl != null) {
            ctl.setSystemBarsAppearance(0,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
        }
        getWindow().setDecorFitsSystemWindows(false);

        buildShell();
        loadApps();
        ui.post(tick);
    }

    @Override protected void onResume() {
        super.onResume();
        String nowStyle = Prefs.iconStyle(this);
        boolean nowLabels = Prefs.labels(this);
        if (!nowStyle.equals(style) || nowLabels != labels) {
            recreate();
        }
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        ui.removeCallbacks(tick);
        pool.shutdownNow();
    }

    // ---------------------------------------------------------------- shell

    private void buildShell() {
        root = new GestureRoot(this, this);
        root.upEnabled = Prefs.gestureUp(this);
        root.downEnabled = Prefs.gestureDown(this);
        root.edgeEnabled = Prefs.gestureEdge(this);
        root.setBackgroundColor(0xFF0B0B12);
        ImageView wallpaper = new ImageView(this);
        wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
        wallpaper.setImageDrawable(Wallpaper.drawable(this, Prefs.wallpaper(this)));
        root.addView(wallpaper, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        content = Ui.vbox(this);
        content.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);

        LinearLayout header = Ui.hbox(this);
        header.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 2));
        LinearLayout clockCol = Ui.vbox(this);
        clock = Ui.text(this, "", 46, Color.WHITE);
        clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        date = Ui.text(this, "", 13, 0xE6FFFFFF);
        clockCol.addView(clock);
        clockCol.addView(date);
        header.addView(clockCol, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView gear = new ImageView(this);
        gear.setImageResource(R.drawable.ic_settings);
        gear.setAlpha(0.9f);
        gear.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        gear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(HomeActivity.this, SettingsActivity.class));
            }
        });
        int gearSize = Ui.dp(this, 44);
        header.addView(gear, new LinearLayout.LayoutParams(gearSize, gearSize));
        content.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        grid = new GridLayout(this);
        grid.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));
        content.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER);
        dock.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        dock.setBackground(Ui.bg(0x26FFFFFF, 30, this));
        LinearLayout.LayoutParams dockLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 84));
        dockLp.leftMargin = Ui.dp(this, 8);
        dockLp.rightMargin = Ui.dp(this, 8);
        dockLp.bottomMargin = Ui.dp(this, 10);
        content.addView(dock, dockLp);

        root.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        buildDrawer();
        root.addView(drawer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top = insets.getInsets(WindowInsets.Type.statusBars()).top;
                int bottom = insets.getInsets(WindowInsets.Type.navigationBars()).bottom;
                content.setPadding(Ui.dp(HomeActivity.this, 10), top + Ui.dp(HomeActivity.this, 6),
                        Ui.dp(HomeActivity.this, 10), bottom);
                drawer.setPadding(0, top, 0, bottom);
                return insets;
            }
        });

        setContentView(root);
        grid.post(new Runnable() {
            @Override public void run() { fillGrid(); }
        });
        dock.post(new Runnable() {
            @Override public void run() { fillDock(); }
        });
        updateClock();
    }

    private void buildDrawer() {
        drawer = new FrameLayout(this);
        drawer.setVisibility(View.GONE);
        View scrim = new View(this);
        scrim.setBackgroundColor(0xE8101016);
        drawer.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout body = Ui.vbox(this);
        body.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), 0);

        LinearLayout top = Ui.hbox(this);
        search = new EditText(this);
        search.setHint("Search apps");
        search.setHintTextColor(0x99FFFFFF);
        search.setTextColor(Color.WHITE);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        search.setSingleLine(true);
        search.setBackground(Ui.bg(0x1FFFFFFF, 22, this));
        search.setPadding(Ui.dp(this, 16), Ui.dp(this, 9), Ui.dp(this, 16), Ui.dp(this, 9));
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { filter(s.toString()); }
        });
        top.addView(search, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView homeBtn = new ImageView(this);
        homeBtn.setImageResource(R.drawable.ic_home);
        homeBtn.setAlpha(0.9f);
        homeBtn.setPadding(Ui.dp(this, 11), Ui.dp(this, 11), Ui.dp(this, 11), Ui.dp(this, 11));
        homeBtn.setBackground(Ui.bg(0x1FFFFFFF, 22, this));
        homeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hideDrawer(); }
        });
        LinearLayout.LayoutParams hb = new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44));
        hb.leftMargin = Ui.dp(this, 8);
        top.addView(homeBtn, hb);
        body.addView(top, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        drawerGrid = new GridLayout(this);
        drawerGrid.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 24));
        scroll.addView(drawerGrid);
        body.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        drawer.addView(body, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    // ---------------------------------------------------------------- apps

    private void loadApps() {
        pool.execute(new Runnable() {
            @Override public void run() {
                final List<Apps.Entry> list = Apps.load(HomeActivity.this);
                for (Apps.Entry e : list) {
                    e.icon = Icons.load(HomeActivity.this, e, iconPx, style);
                }
                ui.post(new Runnable() {
                    @Override public void run() {
                        apps.clear();
                        apps.addAll(list);
                        shown.clear();
                        shown.addAll(apps);
                        fillGrid();
                        fillDock();
                        fillDrawer(shown);
                    }
                });
            }
        });
    }

    private void fillGrid() {
        if (grid == null || grid.getWidth() == 0) return;
        grid.removeAllViews();
        int cols = Prefs.cols(this);
        int rows = Prefs.rows(this);
        grid.setColumnCount(cols);
        grid.setRowCount(rows);
        int cellW = (grid.getWidth() - grid.getPaddingLeft() - grid.getPaddingRight()) / cols;
        int cellH = (grid.getHeight() - grid.getPaddingTop() - grid.getPaddingBottom()) / rows;
        if (cellW <= 0 || cellH <= 0) return;
        int count = Math.min(apps.size(), cols * rows);
        for (int i = 0; i < count; i++) {
            Apps.Entry e = apps.get(i);
            View cell = appCell(e, cellW, cellH, iconPx, labels);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(i / cols), GridLayout.spec(i % cols));
            lp.width = cellW;
            lp.height = cellH;
            grid.addView(cell, lp);
        }
        grid.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                homeMenu();
                return true;
            }
        });
    }

    private void fillDock() {
        if (dock == null || dock.getWidth() == 0) return;
        dock.removeAllViews();
        List<Apps.Entry> quick = Apps.quick(this, apps);
        int slot = dock.getWidth() / 4;
        for (Apps.Entry e : quick) {
            View cell = appCell(e, slot, dock.getHeight(), Ui.dp(this, 52), false);
            dock.addView(cell, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }
    }

    private View appCell(final Apps.Entry e, int w, int h, int sizePx, boolean withLabel) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);

        ImageView iv = new ImageView(this);
        iv.setImageBitmap(e.icon);
        cell.addView(iv, new LinearLayout.LayoutParams(sizePx, sizePx));

        if (withLabel) {
            TextView t = Ui.text(this, e.label, 11.5f, Color.WHITE);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER_HORIZONTAL);
            t.setShadowLayer(8f, 0, 1f, 0xB3000000);
            t.setPadding(Ui.dp(this, 2), Ui.dp(this, 7), Ui.dp(this, 2), 0);
            cell.addView(t, new LinearLayout.LayoutParams(w - Ui.dp(this, 4),
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        cell.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!Apps.launch(HomeActivity.this, e)) {
                    Toast.makeText(HomeActivity.this, "Cannot open " + e.label,
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
        cell.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                appMenu(e);
                return true;
            }
        });
        return cell;
    }

    private void fillDrawer(List<Apps.Entry> list) {
        if (drawerGrid == null) return;
        drawerGrid.removeAllViews();
        int cols = 4;
        drawerGrid.setColumnCount(cols);
        int width = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 24);
        int cellW = width / cols;
        int cellH = Ui.dp(this, 94);
        for (int i = 0; i < list.size(); i++) {
            View cell = appCell(list.get(i), cellW, cellH, Ui.dp(this, 50), true);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(i / cols), GridLayout.spec(i % cols));
            lp.width = cellW;
            lp.height = cellH;
            drawerGrid.addView(cell, lp);
        }
        if (list.isEmpty()) {
            TextView empty = Ui.text(this, "No apps found", 15, 0xCCFFFFFF);
            empty.setPadding(Ui.dp(this, 8), Ui.dp(this, 24), 0, 0);
            drawerGrid.addView(empty);
        }
    }

    private void filter(String q) {
        String needle = q == null ? "" : q.trim().toLowerCase(Locale.getDefault());
        shown.clear();
        if (needle.isEmpty()) {
            shown.addAll(apps);
        } else {
            for (Apps.Entry e : apps) {
                if (e.label.toLowerCase(Locale.getDefault()).contains(needle)
                        || e.pkg.toLowerCase(Locale.getDefault()).contains(needle)) {
                    shown.add(e);
                }
            }
        }
        fillDrawer(shown);
    }

    // ---------------------------------------------------------------- menus

    private void appMenu(final Apps.Entry e) {
        final String[] items = { "App info", "Uninstall" };
        new AlertDialog.Builder(this)
                .setTitle(e.label)
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) {
                            Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:" + e.pkg));
                            try {
                                startActivity(i);
                            } catch (Exception ignored) {
                            }
                        } else {
                            try {
                                startActivity(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + e.pkg)));
                            } catch (Exception ignored) {
                            }
                        }
                    }
                })
                .show();
    }

    private void homeMenu() {
        final String[] items = { "Change wallpaper", "Icon shape", "Launcher settings" };
        new AlertDialog.Builder(this)
                .setTitle("Home screen")
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) pickWallpaper();
                        else if (which == 1) pickIconShape();
                        else startActivity(new Intent(HomeActivity.this, SettingsActivity.class));
                    }
                })
                .show();
    }

    private void pickWallpaper() {
        final String[] keys = Wallpaper.NAMES;
        String[] labels = new String[keys.length];
        for (int i = 0; i < keys.length; i++) labels[i] = Wallpaper.label(keys[i]);
        new AlertDialog.Builder(this)
                .setTitle("Wallpaper")
                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        Prefs.get(HomeActivity.this).edit()
                                .putString(Prefs.WALLPAPER, keys[which]).apply();
                        recreate();
                    }
                }).show();
    }

    private void pickIconShape() {
        final String[] values = { Prefs.STYLE_IOS, Prefs.STYLE_CIRCLE, Prefs.STYLE_ORIGINAL };
        final String[] labels = { "iOS squircle", "Circle", "Original icon" };
        new AlertDialog.Builder(this)
                .setTitle("Icon shape")
                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        Prefs.get(HomeActivity.this).edit()
                                .putString(Prefs.ICON_STYLE, values[which]).apply();
                        recreate();
                    }
                }).show();
    }

    // ---------------------------------------------------------------- drawer

    private void showDrawer() {
        if (drawer.getVisibility() == View.VISIBLE) return;
        root.downEnabled = false;
        root.upEnabled = false;
        filter("");
        search.setText("");
        drawer.setVisibility(View.VISIBLE);
        drawer.setAlpha(0f);
        drawer.setTranslationY(Ui.dp(this, 40));
        drawer.animate().alpha(1f).translationY(0f).setDuration(180).start();
    }

    private void hideDrawer() {
        if (drawer.getVisibility() != View.VISIBLE) return;
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(drawer.getWindowToken(), 0);
        drawer.animate().alpha(0f).translationY(Ui.dp(this, 30)).setDuration(150)
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        drawer.setVisibility(View.GONE);
                        search.setText("");
                        root.downEnabled = Prefs.gestureDown(HomeActivity.this);
                        root.upEnabled = Prefs.gestureUp(HomeActivity.this);
                        root.edgeEnabled = Prefs.gestureEdge(HomeActivity.this);
                    }
                }).start();
    }

    private boolean drawerOpen() {
        return drawer != null && drawer.getVisibility() == View.VISIBLE;
    }

    private void expandShade() {
        try {
            Object svc = getSystemService(Context.STATUS_BAR_SERVICE);
            Method m = svc.getClass().getMethod("expandNotificationsPanel");
            m.invoke(svc);
        } catch (Exception ex) {
            Toast.makeText(this, "This device does not allow opening the panel",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------------------------------------------------------- clock

    private void updateClock() {
        Date now = new Date();
        clock.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(now));
        date.setText(new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now));
    }

    // ---------------------------------------------------------------- gestures

    @Override public void onSwipeUp() {
        if (drawerOpen()) hideDrawer();
        else if (Prefs.gestureUp(this)) showDrawer();
    }

    @Override public void onSwipeDown() {
        if (drawerOpen()) return;
        if (Prefs.gestureDown(this)) expandShade();
    }

    @Override public void onEdgeBack() {
        if (Prefs.gestureEdge(this)) back();
    }

    private void back() {
        if (drawerOpen()) hideDrawer();
    }

    @Override public void onBackPressed() {
        if (drawerOpen()) {
            hideDrawer();
            return;
        }
        super.onBackPressed();
    }
}
