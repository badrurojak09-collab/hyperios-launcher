package com.hyperios.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.content.IntentFilter;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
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

/** Home screen: iOS icons, One UI settings, HyperOS gestures and pages. */
public class HomeActivity extends Activity implements GestureRoot.Listener {

    private GestureRoot root;
    private LinearLayout shell, dock, dots, suggested;
    private FrameLayout pageHost, drawer;
    private View pageHome, pageWidget, sheetScrim;
    private FrameLayout sheet;
    private GridLayout grid, drawerGrid;
    private EditText search;
    private TextView clock, date, bigClock, bigDate, tabAll, tabRecent;
    private TextView widgetBattery, widgetBatteryNote, torchTileState;

    private final List<Apps.Entry> apps = new ArrayList<>();
    private final List<Apps.Entry> shown = new ArrayList<>();
    private final List<View> pages = new ArrayList<>();
    private final ExecutorService pool = Executors.newFixedThreadPool(2);
    private final Handler ui = new Handler(Looper.getMainLooper());

    private int iconPx;
    private String signature;
    private boolean widgetPage;
    private int pageIndex;
    private boolean recentTab;
    private boolean torch;
    private boolean gridDirty = true, dockDirty = true;
    private int gridW, gridH;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            updateClock();
            ui.postDelayed(this, 15000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        signature = Prefs.signature(this);
        widgetPage = Prefs.widgetPage(this);
        iconPx = Ui.dp(this, Prefs.iconSizeDp(this));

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
        if (!Prefs.signature(this).equals(signature)) {
            recreate();
            return;
        }
        gridDirty = true;
        fillGrid();
        updateTabs();
        if (drawer != null && drawer.getVisibility() == View.VISIBLE) filter(search.getText().toString());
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

        shell = Ui.vbox(this);

        pageHost = new FrameLayout(this);
        pageHome = buildHomePage();
        pageWidget = buildWidgetPage();
        pageHost.addView(pageHome, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        pageHost.addView(pageWidget, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        pages.clear();
        pages.add(pageHome);
        pages.add(pageWidget);
        pageIndex = 0;
        pageHome.setVisibility(View.VISIBLE);
        pageWidget.setVisibility(View.GONE);
        shell.addView(pageHost, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        dots = new LinearLayout(this);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        dots.setGravity(Gravity.CENTER);
        dots.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 4));
        shell.addView(dots, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 18)));
        buildDots();

        dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER);
        dock.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        dock.setBackground(Ui.bg(0x26FFFFFF, 30, this));
        LinearLayout.LayoutParams dockLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 84));
        dockLp.leftMargin = Ui.dp(this, 10);
        dockLp.rightMargin = Ui.dp(this, 10);
        dockLp.bottomMargin = Ui.dp(this, 10);
        shell.addView(dock, dockLp);

        root.addView(shell, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        buildDrawer();
        root.addView(drawer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        buildSheet();
        root.addView(sheet, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top = insets.getInsets(WindowInsets.Type.statusBars()).top;
                int bottom = insets.getInsets(WindowInsets.Type.navigationBars()).bottom;
                shell.setPadding(Ui.dp(HomeActivity.this, 8), top + Ui.dp(HomeActivity.this, 4),
                        Ui.dp(HomeActivity.this, 8), bottom);
                drawer.setPadding(0, top, 0, bottom);
                return insets;
            }
        });

        setContentView(root);
        gridDirty = true;
        dockDirty = true;
        grid.post(new Runnable() {
            @Override public void run() { fillGrid(); }
        });
        dock.post(new Runnable() {
            @Override public void run() { fillDock(); }
        });
        updateClock();
    }

    private View buildHomePage() {
        LinearLayout page = Ui.vbox(this);

        LinearLayout header = Ui.hbox(this);
        header.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 4), 0);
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
        page.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        grid = new GridLayout(this);
        grid.setPadding(Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6));
        grid.setLongClickable(true);
        grid.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                showSheet();
                return true;
            }
        });
        page.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        page.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                showSheet();
                return true;
            }
        });
        return page;
    }

    private View buildWidgetPage() {
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout col = Ui.vbox(this);
        col.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 12));

        LinearLayout searchCard = Ui.hbox(this);
        searchCard.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 14));
        searchCard.setBackground(Ui.bg(0x26FFFFFF, 24, this));
        TextView hint = Ui.text(this, "Search apps", 15, 0xCCFFFFFF);
        searchCard.addView(hint, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        searchCard.addView(Ui.text(this, "⌕", 20, 0xCCFFFFFF));
        searchCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showDrawer();
                search.requestFocus();
            }
        });
        col.addView(searchCard);

        TextView section = Ui.text(this, "HYPEROS WIDGETS", 11.5f, 0xB3FFFFFF);
        section.setLetterSpacing(0.08f);
        section.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        section.setPadding(Ui.dp(this, 6), Ui.dp(this, 18), 0, Ui.dp(this, 2));
        col.addView(section);

        LinearLayout clockCard = Ui.card(this, true);
        clockCard.setOrientation(LinearLayout.HORIZONTAL);
        clockCard.setGravity(Gravity.CENTER_VERTICAL);
        clockCard.setBackground(Ui.bg(0x1FFFFFFF, 30, this));
        clockCard.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 18));
        LinearLayout.LayoutParams ccLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ccLp.topMargin = Ui.dp(this, 12);
        LinearLayout clockCol = Ui.vbox(this);
        bigClock = Ui.text(this, "", 62, Color.WHITE);
        bigClock.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
        bigClock.setIncludeFontPadding(false);
        bigDate = Ui.text(this, "", 14, 0xE6FFFFFF);
        bigDate.setPadding(0, Ui.dp(this, 6), 0, 0);
        clockCol.addView(bigClock);
        clockCol.addView(bigDate);
        clockCard.addView(clockCol, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout batteryCol = Ui.vbox(this);
        batteryCol.setGravity(Gravity.END);
        widgetBattery = Ui.text(this, "", 30, Color.WHITE);
        widgetBattery.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        widgetBattery.setGravity(Gravity.END);
        widgetBatteryNote = Ui.text(this, "Battery", 12, 0x99FFFFFF);
        widgetBatteryNote.setGravity(Gravity.END);
        batteryCol.addView(widgetBattery);
        batteryCol.addView(widgetBatteryNote);
        clockCard.addView(batteryCol, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(clockCard, ccLp);

        LinearLayout control = Ui.card(this, true);
        control.setBackground(Ui.bg(0x1FFFFFFF, 30, this));
        control.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        LinearLayout.LayoutParams ctlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ctlLp.topMargin = Ui.dp(this, 12);
        TextView ctlTitle = Ui.text(this, "Control center", 13, 0xCCFFFFFF);
        ctlTitle.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 10));
        control.addView(ctlTitle);

        LinearLayout rowA = Ui.hbox(this);
        rowA.addView(toggleTile("Wi-Fi", "Open panel", new Runnable() {
            @Override public void run() { openPanel(Settings.Panel.ACTION_INTERNET_CONNECTIVITY); }
        }), tileLp(true));
        rowA.addView(toggleTile("Bluetooth", "Open panel", new Runnable() {
            @Override public void run() { openPanel("android.settings.BLUETOOTH_SETTINGS"); }
        }), tileLp(false));
        control.addView(rowA, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout rowB = Ui.hbox(this);
        LinearLayout torchTile = toggleTile("Torch", "Off", new Runnable() {
            @Override public void run() { toggleTorch(); }
        });
        rowB.addView(torchTile, tileLp(true));
        rowB.addView(toggleTile("Sound", "Open panel", new Runnable() {
            @Override public void run() {
                try {
                    startActivity(new Intent(Settings.ACTION_SOUND_SETTINGS));
                } catch (Exception ignored) {}
            }
        }), tileLp(false));
        LinearLayout.LayoutParams rowBLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowBLp.topMargin = Ui.dp(this, 8);
        control.addView(rowB, rowBLp);
        col.addView(control, ctlLp);

        LinearLayout lockCard = Ui.card(this, true);
        lockCard.setOrientation(LinearLayout.HORIZONTAL);
        lockCard.setGravity(Gravity.CENTER_VERTICAL);
        lockCard.setBackground(Ui.bg(0x1FFFFFFF, 30, this));
        lockCard.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        LinearLayout lockCol = Ui.vbox(this);
        TextView lockTitle = Ui.text(this, "Lock screen", 15, Color.WHITE);
        lockCol.addView(lockTitle);
        TextView lockSub = Ui.text(this, "Big clock, greeting and quick actions", 12, 0x99FFFFFF);
        lockSub.setPadding(0, Ui.dp(this, 3), 0, 0);
        lockCol.addView(lockSub);
        lockCard.addView(lockCol, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        lockCard.addView(Ui.text(this, "\u203A", 24, 0x99FFFFFF));
        Ui.clickable(lockCard);
        lockCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(HomeActivity.this, LockActivity.class));
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            }
        });
        LinearLayout.LayoutParams lockLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lockLp.topMargin = Ui.dp(this, 12);
        col.addView(lockCard, lockLp);

        LinearLayout appsCard = Ui.card(this, true);
        appsCard.setBackground(Ui.bg(0x1FFFFFFF, 28, this));
        appsCard.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 14));
        LinearLayout.LayoutParams acLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        acLp.topMargin = Ui.dp(this, 12);
        TextView t = Ui.text(this, "Frequently used", 13, 0xCCFFFFFF);
        t.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 10));
        appsCard.addView(t);
        suggested = Ui.hbox(this);
        suggested.setGravity(Gravity.START);
        appsCard.addView(suggested, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(appsCard, acLp);

        TextView hint2 = Ui.text(this, "Swipe left or right to change page", 12, 0x99FFFFFF);
        hint2.setPadding(Ui.dp(this, 8), Ui.dp(this, 16), 0, 0);
        col.addView(hint2);

        scroll.addView(col, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    private LinearLayout.LayoutParams tileLp(boolean first) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = first ? 0 : Ui.dp(this, 8);
        return lp;
    }

    private LinearLayout toggleTile(String label, String state, final Runnable action) {
        LinearLayout tile = Ui.vbox(this);
        tile.setBackground(Ui.bg(0x1AFFFFFF, 22, this));
        tile.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        TextView name = Ui.text(this, label, 14, Color.WHITE);
        tile.addView(name);
        TextView sub = Ui.text(this, state, 11.5f, 0x99FFFFFF);
        sub.setPadding(0, Ui.dp(this, 2), 0, 0);
        tile.addView(sub);
        if ("Torch".equals(label)) torchTileState = sub;
        Ui.clickable(tile);
        tile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        return tile;
    }

    private View tile(final String label, final Runnable action) {
        TextView t = Ui.text(this, label, 13, Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setBackground(Ui.bg(0x1FFFFFFF, 20, this));
        t.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 18));
        Ui.clickable(t);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        return t;
    }

    private void buildDots() {
        if (dots == null) return;
        dots.removeAllViews();
        int count = widgetPage ? 2 : 1;
        for (int i = 0; i < count; i++) {
            View d = new View(this);
            d.setBackground(Ui.bg(i == pageIndex ? 0xFFFFFFFF : 0x66FFFFFF, 4, this));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 7),
                    Ui.dp(this, 7));
            lp.leftMargin = Ui.dp(this, 3);
            lp.rightMargin = Ui.dp(this, 3);
            dots.addView(d, lp);
        }
    }

    private void buildDrawer() {
        drawer = new FrameLayout(this);
        drawer.setVisibility(View.GONE);
        View scrim = new View(this);
        scrim.setBackgroundColor(0xF2101016);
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

        LinearLayout tabs = Ui.hbox(this);
        tabs.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), 0, 0);
        tabAll = tabLabel("All apps");
        tabRecent = tabLabel("Recent");
        tabAll.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                recentTab = false;
                updateTabs();
                filter(search.getText().toString());
            }
        });
        tabRecent.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                recentTab = true;
                updateTabs();
                filter(search.getText().toString());
            }
        });
        tabs.addView(tabAll);
        tabs.addView(tabRecent);
        body.addView(tabs, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        drawerGrid = new GridLayout(this);
        drawerGrid.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 24));
        scroll.addView(drawerGrid);
        body.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        drawer.addView(body, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        updateTabs();
    }

    private TextView tabLabel(String text) {
        TextView t = Ui.text(this, text, 14, 0x99FFFFFF);
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        t.setBackground(Ui.bg(0x1AFFFFFF, 16, this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = Ui.dp(this, 8);
        t.setLayoutParams(lp);
        Ui.clickable(t);
        return t;
    }

    private void updateTabs() {
        if (tabAll == null) return;
        tabAll.setTextColor(recentTab ? 0x99FFFFFF : Color.WHITE);
        tabRecent.setTextColor(recentTab ? Color.WHITE : 0x99FFFFFF);
        tabAll.setBackground(Ui.bg(recentTab ? 0x1AFFFFFF : 0x33FFFFFF, 16, this));
        tabRecent.setBackground(Ui.bg(recentTab ? 0x33FFFFFF : 0x1AFFFFFF, 16, this));
    }

    // ---------------------------------------------------------------- sheet

    private void buildSheet() {
        sheet = new FrameLayout(this);
        sheet.setVisibility(View.GONE);
        sheetScrim = new View(this);
        sheetScrim.setBackgroundColor(0x99000000);
        sheetScrim.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hideSheet(); }
        });
        sheet.addView(sheetScrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout panel = Ui.vbox(this);
        panel.setBackground(Ui.bg(0xF21C1C20, 26, this));
        panel.setPadding(Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 20));

        TextView title = Ui.text(this, "Home screen", 15, Color.WHITE);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setPadding(Ui.dp(this, 6), 0, 0, Ui.dp(this, 12));
        panel.addView(title);

        LinearLayout row1 = Ui.hbox(this);
        row1.addView(sheetTile("Wallpaper", new Runnable() {
            @Override public void run() {
                hideSheet();
                pickWallpaper();
            }
        }), tileLp(true));
        row1.addView(sheetTile("Icons", new Runnable() {
            @Override public void run() {
                hideSheet();
                pickIconShape();
            }
        }), tileLp(false));
        panel.addView(row1);

        LinearLayout row2 = Ui.hbox(this);
        row2.addView(sheetTile("Home grid", new Runnable() {
            @Override public void run() {
                hideSheet();
                startActivity(new Intent(HomeActivity.this, SettingsActivity.class));
            }
        }), tileLp(true));
        row2.addView(sheetTile("Settings", new Runnable() {
            @Override public void run() {
                hideSheet();
                startActivity(new Intent(HomeActivity.this, SettingsActivity.class));
            }
        }), tileLp(false));
        LinearLayout.LayoutParams row2Lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        row2Lp.topMargin = Ui.dp(this, 10);
        panel.addView(row2, row2Lp);

        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        panelLp.leftMargin = Ui.dp(this, 8);
        panelLp.rightMargin = Ui.dp(this, 8);
        panelLp.bottomMargin = Ui.dp(this, 10);
        sheet.addView(panel, panelLp);
    }

    private View sheetTile(final String label, final Runnable action) {
        TextView t = Ui.text(this, label, 14, Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.bg(0x24FFFFFF, 20, this));
        t.setPadding(0, Ui.dp(this, 20), 0, Ui.dp(this, 20));
        Ui.clickable(t);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        return t;
    }

    private void showSheet() {
        if (sheet == null || sheet.getVisibility() == View.VISIBLE) return;
        sheet.setVisibility(View.VISIBLE);
        sheet.setAlpha(0f);
        sheet.animate().alpha(1f).setDuration(150).start();
    }

    private void hideSheet() {
        if (sheet == null || sheet.getVisibility() != View.VISIBLE) return;
        sheet.animate().alpha(0f).setDuration(120).withEndAction(new Runnable() {
            @Override public void run() { sheet.setVisibility(View.GONE); }
        }).start();
    }

    // ---------------------------------------------------------------- paging

    private int pageCount() {
        return widgetPage ? 2 : 1;
    }

    private void showPage(int target) {
        if (target < 0 || target >= pageCount() || target == pageIndex) return;
        int dir = target > pageIndex ? 1 : -1;
        View out = pages.get(pageIndex);
        View in = pages.get(target);
        final View done = out;
        in.setVisibility(View.VISIBLE);
        in.setAlpha(0f);
        in.setTranslationX(dir * getResources().getDisplayMetrics().widthPixels * 0.18f);
        in.animate().alpha(1f).translationX(0f).setDuration(190).start();
        out.animate().alpha(0f)
                .translationX(-dir * getResources().getDisplayMetrics().widthPixels * 0.18f)
                .setDuration(190).withEndAction(new Runnable() {
                    @Override public void run() {
                        done.setVisibility(View.GONE);
                        done.setAlpha(1f);
                        done.setTranslationX(0f);
                    }
                }).start();
        pageIndex = target;
        buildDots();
        root.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
    }

    // ---------------------------------------------------------------- apps

    private void loadApps() {
        pool.execute(new Runnable() {
            @Override public void run() {
                final List<Apps.Entry> list = Apps.load(HomeActivity.this);
                for (Apps.Entry e : list) {
                    e.icon = Icons.load(HomeActivity.this, e, iconPx, Prefs.iconStyle(HomeActivity.this));
                }
                ui.post(new Runnable() {
                    @Override public void run() {
                        apps.clear();
                        apps.addAll(Apps.visible(HomeActivity.this, list));
                        shown.clear();
                        shown.addAll(apps);
                        gridDirty = true;
                        dockDirty = true;
                        fillGrid();
                        fillDock();
                        fillSuggested();
                        fillDrawer();
                    }
                });
            }
        });
    }

    private void fillGrid() {
        if (grid == null) return;
        int w = grid.getWidth(), h = grid.getHeight();
        if (w == 0 || h == 0) return;
        if (!gridDirty && w == gridW && h == gridH) return;
        gridDirty = false;
        gridW = w;
        gridH = h;
        grid.removeAllViews();
        int cols = Prefs.cols(this);
        int rows = Prefs.rows(this);
        grid.setColumnCount(cols);
        grid.setRowCount(rows);
        int cellW = (w - grid.getPaddingLeft() - grid.getPaddingRight()) / cols;
        int cellH = (h - grid.getPaddingTop() - grid.getPaddingBottom()) / rows;
        if (cellW <= 0 || cellH <= 0) return;
        int count = Math.min(apps.size(), cols * rows);
        for (int i = 0; i < count; i++) {
            Apps.Entry e = apps.get(i);
            View cell = appCell(e, cellW, cellH, iconPx, Prefs.labels(this), false);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(i / cols), GridLayout.spec(i % cols));
            lp.width = cellW;
            lp.height = cellH;
            grid.addView(cell, lp);
        }
    }

    private void fillDock() {
        if (dock == null || dock.getWidth() == 0) return;
        if (!dockDirty) return;
        dockDirty = false;
        dock.removeAllViews();
        List<Apps.Entry> quick = Apps.quick(this, apps);
        int slot = dock.getWidth() / 4;
        for (Apps.Entry e : quick) {
            View cell = appCell(e, slot, dock.getHeight(), Ui.dp(this, 52), false, false);
            dock.addView(cell, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }
    }

    private void fillSuggested() {
        if (suggested == null) return;
        suggested.removeAllViews();
        List<Apps.Entry> recent = Apps.recent(this, apps);
        List<Apps.Entry> pick = new ArrayList<>();
        for (Apps.Entry e : recent) {
            if (pick.size() == 4) break;
            pick.add(e);
        }
        for (Apps.Entry e : apps) {
            if (pick.size() == 4) break;
            if (!pick.contains(e)) pick.add(e);
        }
        for (Apps.Entry e : pick) {
            int size = Ui.dp(this, 52);
            View cell = appCell(e, getResources().getDisplayMetrics().widthPixels / 6,
                    Ui.dp(this, 80), size, true, true);
            suggested.addView(cell, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
    }

    private View appCell(final Apps.Entry e, int w, int h, int sizePx, boolean withLabel,
                         boolean compact) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);

        ImageView iv = new ImageView(this);
        if (e.icon != null) iv.setImageBitmap(e.icon);
        cell.addView(iv, new LinearLayout.LayoutParams(sizePx, sizePx));

        if (withLabel) {
            TextView t = Ui.text(this, e.label, 11.5f, Color.WHITE);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER_HORIZONTAL);
            t.setShadowLayer(8f, 0, 1f, 0xB3000000);
            t.setPadding(Ui.dp(this, 2), Ui.dp(this, 7), Ui.dp(this, 2), 0);
            cell.addView(t, new LinearLayout.LayoutParams(Math.max(w - Ui.dp(this, 4),
                    Ui.dp(this, 24)), ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        cell.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { open(e); }
        });
        cell.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                appMenu(e);
                return true;
            }
        });
        return cell;
    }

    private void open(Apps.Entry e) {
        Apps.record(this, e);
        hideDrawer();
        if (!Apps.launch(this, e)) {
            Toast.makeText(this, "Cannot open " + e.label, Toast.LENGTH_SHORT).show();
        }
    }

    private void fillDrawer() {
        filter(search == null ? "" : search.getText().toString());
    }

    private void renderDrawer(List<Apps.Entry> list) {
        if (drawerGrid == null) return;
        drawerGrid.removeAllViews();
        int cols = 4;
        drawerGrid.setColumnCount(cols);
        int width = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 24);
        int cellW = width / cols;
        int cellH = Ui.dp(this, 92);
        boolean headers = !recentTab;
        int row = 0, col = 0;
        char last = 0;
        for (int i = 0; i < list.size(); i++) {
            Apps.Entry e = list.get(i);
            if (headers && e.label.length() > 0) {
                char letter = Character.toUpperCase(e.label.charAt(0));
                if (letter != last) {
                    if (col != 0) {
                        row++;
                        col = 0;
                    }
                    TextView h = Ui.text(this, String.valueOf(letter), 12.5f, 0x99FFFFFF);
                    h.setTypeface(h.getTypeface(), Typeface.BOLD);
                    h.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), 0, Ui.dp(this, 2));
                    GridLayout.LayoutParams hp = new GridLayout.LayoutParams(
                            GridLayout.spec(row), GridLayout.spec(0, cols));
                    hp.width = cellW * cols;
                    hp.height = Ui.dp(this, 30);
                    drawerGrid.addView(h, hp);
                    row++;
                    last = letter;
                }
            }
            View cell = appCell(e, cellW, cellH, Ui.dp(this, 50), true, true);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(row), GridLayout.spec(col));
            lp.width = cellW;
            lp.height = cellH;
            drawerGrid.addView(cell, lp);
            if (++col == cols) {
                col = 0;
                row++;
            }
        }
        if (list.isEmpty()) {
            TextView empty = Ui.text(this,
                    recentTab ? "No recent apps yet" : "No apps found", 15, 0xCCFFFFFF);
            empty.setPadding(Ui.dp(this, 8), Ui.dp(this, 24), 0, 0);
            drawerGrid.addView(empty);
        }
    }

    private void filter(String q) {
        String needle = q == null ? "" : q.trim().toLowerCase(Locale.getDefault());
        shown.clear();
        List<Apps.Entry> base = recentTab ? Apps.recent(this, apps) : apps;
        if (needle.isEmpty()) {
            shown.addAll(base);
        } else {
            for (Apps.Entry e : base) {
                if (e.label.toLowerCase(Locale.getDefault()).contains(needle)
                        || e.pkg.toLowerCase(Locale.getDefault()).contains(needle)) {
                    shown.add(e);
                }
            }
        }
        renderDrawer(shown);
    }

    // ---------------------------------------------------------------- menus

    private void appMenu(final Apps.Entry e) {
        final String[] items = { "App info", "Uninstall", "Hide from home" };
        new AlertDialog.Builder(this)
                .setTitle(e.label)
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) {
                            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:" + e.pkg));
                            try {
                                startActivity(i);
                            } catch (Exception ignored) {
                            }
                        } else if (which == 1) {
                            try {
                                startActivity(new Intent(Intent.ACTION_DELETE,
                                        Uri.parse("package:" + e.pkg)));
                            } catch (Exception ignored) {
                            }
                        } else {
                            Apps.setHidden(HomeActivity.this, e.pkg, true);
                            apps.remove(e);
                            gridDirty = true;
                            fillGrid();
                            fillDock();
                            fillSuggested();
                            fillDrawer();
                            Toast.makeText(HomeActivity.this,
                                    "Hidden. Show it again in Settings > Hidden apps",
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .show();
    }

    private void pickWallpaper() {
        final String[] keys = Wallpaper.NAMES;
        String[] labels = new String[keys.length];
        for (int i = 0; i < keys.length; i++) labels[i] = Wallpaper.label(keys[i]);
        int current = 0;
        for (int i = 0; i < keys.length; i++) {
            if (keys[i].equals(Prefs.wallpaper(this))) current = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("Wallpaper")
                .setSingleChoiceItems(labels, current,
                        new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                Prefs.get(HomeActivity.this).edit()
                                        .putString(Prefs.WALLPAPER, keys[which]).apply();
                                d.dismiss();
                                recreate();
                            }
                        }).show();
    }

    private void pickIconShape() {
        final String[] values = { Prefs.STYLE_IOS, Prefs.STYLE_CIRCLE, Prefs.STYLE_ORIGINAL };
        final String[] labels = { "iOS squircle", "Circle", "Original icon" };
        int current = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(Prefs.iconStyle(this))) current = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("Icon shape")
                .setSingleChoiceItems(labels, current,
                        new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                Prefs.get(HomeActivity.this).edit()
                                        .putString(Prefs.ICON_STYLE, values[which]).apply();
                                d.dismiss();
                                recreate();
                            }
                        }).show();
    }

    // ---------------------------------------------------------------- drawer

    private void showDrawer() {
        if (drawer.getVisibility() == View.VISIBLE) return;
        root.downEnabled = false;
        root.upEnabled = false;
        root.horizontalEnabled = false;
        filter("");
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
                        root.horizontalEnabled = true;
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

    private void openPanel(String action) {
        try {
            startActivity(new Intent(action));
        } catch (Exception ex) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {}
        }
    }

    private void toggleTorch() {
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            String id = cm.getCameraIdList()[0];
            torch = !torch;
            cm.setTorchMode(id, torch);
            if (torchTileState != null) torchTileState.setText(torch ? "On" : "Off");
            Toast.makeText(this, torch ? "Torch on" : "Torch off", Toast.LENGTH_SHORT).show();
        } catch (Exception ex) {
            Toast.makeText(this, "Torch is not available", Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------------------------------------------------------- clock

    private void updateClock() {
        Date now = new Date();
        String hm = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(now);
        String d = new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now);
        if (clock != null) clock.setText(hm);
        if (date != null) date.setText(d);
        if (bigClock != null) bigClock.setText(hm);
        if (bigDate != null) bigDate.setText(d);
        updateBattery();
    }

    private void updateBattery() {
        try {
            Intent status = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (status == null) return;
            int level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int pct = scale > 0 && level >= 0 ? level * 100 / scale : -1;
            boolean charging = status.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    == BatteryManager.BATTERY_STATUS_CHARGING;
            if (widgetBattery != null) widgetBattery.setText(pct >= 0 ? pct + "%" : "--");
            if (widgetBatteryNote != null) {
                widgetBatteryNote.setText(charging ? "Charging" : "Battery");
            }
        } catch (Exception ignored) {
        }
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

    @Override public void onSwipeLeft() {
        if (drawerOpen() || sheet.getVisibility() == View.VISIBLE) return;
        showPage(pageIndex + 1);
    }

    @Override public void onSwipeRight() {
        if (drawerOpen() || sheet.getVisibility() == View.VISIBLE) return;
        showPage(pageIndex - 1);
    }

    @Override public void onDoubleTap() {
        if (drawerOpen()) {
            hideDrawer();
            return;
        }
        showDrawer();
        search.requestFocus();
    }

    private void back() {
        if (drawerOpen()) {
            hideDrawer();
        } else if (sheet != null && sheet.getVisibility() == View.VISIBLE) {
            hideSheet();
        } else if (pageIndex != 0) {
            showPage(0);
        }
    }

    @Override public void onBackPressed() {
        if (drawerOpen() || (sheet != null && sheet.getVisibility() == View.VISIBLE)
                || pageIndex != 0) {
            back();
            return;
        }
        super.onBackPressed();
    }
}
