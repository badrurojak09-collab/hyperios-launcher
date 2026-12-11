package com.hyperios.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.text.InputType;
import android.text.TextUtils;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsetsController;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayDeque;
import java.util.Deque;

/** One UI style settings. */
public class SettingsActivity extends Activity implements GestureRoot.Listener {

    private GestureRoot root;
    private LinearLayout host;
    private boolean dark;
    private final Deque<Runnable> nav = new ArrayDeque<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        dark = Prefs.dark(this);
        int page = dark ? 0xFF000000 : Ui.PAGE_LIGHT;
        getWindow().setStatusBarColor(page);
        getWindow().setNavigationBarColor(page);
        // getDecorView() installs the decor view. Without it getInsetsController() crashes.
        WindowInsetsController ctl = getWindow().getDecorView().getWindowInsetsController();
        if (ctl != null) {
            int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            ctl.setSystemBarsAppearance(dark ? 0 : light, light);
        }

        root = new GestureRoot(this, this);
        root.upEnabled = false;
        root.downEnabled = false;
        root.edgeEnabled = Prefs.gestureEdge(this);
        root.setBackgroundColor(page);

        host = Ui.vbox(this);
        host.setBackgroundColor(page);
        root.addView(host, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets insets) {
                host.setPadding(0, insets.getInsets(android.view.WindowInsets.Type.statusBars()).top,
                        0, insets.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom);
                return insets;
            }
        });
        setContentView(root);
        go(new Runnable() {
            @Override public void run() { rootPage(); }
        });
    }

    private void go(Runnable page) {
        nav.push(page);
        page.run();
    }

    private void back() {
        if (nav.size() > 1) {
            nav.pop();
            Runnable top = nav.peek();
            if (top != null) top.run();
        } else {
            finish();
        }
    }

    private void setPage(View page) {
        host.removeAllViews();
        host.addView(page, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private int pageColor() { return dark ? 0xFF000000 : Ui.PAGE_LIGHT; }
    private int cardColor() { return dark ? Ui.CARD_DARK : Ui.CARD_LIGHT; }
    private int textColor() { return dark ? Ui.TEXT_DARK : Ui.TEXT_LIGHT; }
    private int subColor() { return dark ? Ui.SUB_DARK : Ui.SUB_LIGHT; }

    // ------------------------------------------------------------ page frame

    private View page(String title, boolean withBack, View... blocks) {
        LinearLayout page = Ui.vbox(this);
        page.setBackgroundColor(pageColor());

        LinearLayout bar = Ui.hbox(this);
        bar.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 2));
        if (withBack) {
            TextView arrow = Ui.text(this, "‹", 34, textColor());
            arrow.setGravity(Gravity.CENTER);
            arrow.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
            Ui.clickable(arrow);
            arrow.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { back(); }
            });
            bar.addView(arrow, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        }
        TextView t = Ui.text(this, title, 22, textColor());
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(withBack ? Ui.dp(this, 4) : Ui.dp(this, 14), 0, 0, 0);
        bar.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = Ui.vbox(this);
        content.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 32));
        for (View v : blocks) content.addView(v);
        scroll.addView(content);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setPage(page);
        return page;
    }

    // ------------------------------------------------------------ root page

    private void rootPage() {
        LinearLayout content = Ui.vbox(this);

        LinearLayout hero = Ui.card(this, dark);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));

        View tile = new View(this);
        GradientDrawable tileBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[] { 0xFF4E8DFF, 0xFF2F4BFF });
        tileBg.setCornerRadius(Ui.dp(this, 14));
        tile.setBackground(tileBg);
        hero.addView(tile, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));

        LinearLayout heroCol = Ui.vbox(this);
        heroCol.setPadding(Ui.dp(this, 14), 0, 0, 0);
        TextView name = Ui.text(this, "HyperIOS Launcher", 17, textColor());
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        heroCol.addView(name);
        heroCol.addView(Ui.text(this, "Version " + BuildConfig.VERSION_NAME, 13, subColor()));
        hero.addView(heroCol);
        content.addView(hero);

        content.addView(heading("Home screen"));
        LinearLayout homeCard = Ui.card(this, dark);
        addRow(homeCard, Ui.row(this, "Home grid", Prefs.cols(this) + " x " + Prefs.rows(this)
                + " icons", dark, Ui.chevron(this, dark)), new Runnable() {
            @Override public void run() { gridPage(); }
        });
        Ui.divider(this, homeCard, dark);
        addRow(homeCard, Ui.row(this, "Wallpaper", Wallpaper.label(Prefs.wallpaper(this)),
                dark, Ui.chevron(this, dark)), new Runnable() {
            @Override public void run() { wallpaperPage(); }
        });
        Ui.divider(this, homeCard, dark);
        addRow(homeCard, Ui.row(this, "Icon size", iconSizeLabel(Prefs.iconSize(this)),
                dark, Ui.chevron(this, dark)), new Runnable() {
            @Override public void run() { iconSizePage(); }
        });
        Ui.divider(this, homeCard, dark);
        addRow(homeCard, Ui.row(this, "Hidden apps", Apps.hidden(this).size() + " hidden",
                dark, Ui.chevron(this, dark)), new Runnable() {
            @Override public void run() { hiddenPage(); }
        });
        Ui.divider(this, homeCard, dark);
        addRow(homeCard, switchRow("App labels", "Show names under icons", Prefs.labels(this),
                new Toggle() {
                    @Override public void set(boolean on) {
                        Prefs.get(SettingsActivity.this).edit()
                                .putBoolean(Prefs.LABELS, on).apply();
                    }
                }), null);
        Ui.divider(this, homeCard, dark);
        addRow(homeCard, switchRow("Second page", "Clock, toggles and frequent apps",
                Prefs.widgetPage(this), new Toggle() {
                    @Override public void set(boolean on) {
                        Prefs.get(SettingsActivity.this).edit()
                                .putBoolean(Prefs.WIDGET_PAGE, on).apply();
                    }
                }), null);
        content.addView(homeCard);

        content.addView(heading("Appearance"));
        LinearLayout lookCard = Ui.card(this, dark);
        addRow(lookCard, Ui.row(this, "Icon shape", iconLabel(Prefs.iconStyle(this)),
                dark, Ui.chevron(this, dark)), new Runnable() {
            @Override public void run() { iconPage(); }
        });
        Ui.divider(this, lookCard, dark);
        addRow(lookCard, switchRow("Dark theme", "Applied to settings and menus", dark,
                new Toggle() {
                    @Override public void set(boolean on) {
                        Prefs.get(SettingsActivity.this).edit()
                                .putBoolean(Prefs.DARK, on).apply();
                        recreate();
                    }
                }), null);
        content.addView(lookCard);

        content.addView(heading("Lock screen"));
        LinearLayout lockCard = Ui.card(this, dark);
        addRow(lockCard, Ui.row(this, "Lock screen", lockStyleLabel(Prefs.lockStyle(this))
                + " clock", dark, Ui.chevron(this, dark)), new Runnable() {
            @Override public void run() { lockPage(); }
        });
        Ui.divider(this, lockCard, dark);
        addRow(lockCard, switchRow("Quick actions", "Torch, camera and phone",
                Prefs.lockActions(this), new Toggle() {
                    @Override public void set(boolean on) {
                        Prefs.get(SettingsActivity.this).edit()
                                .putBoolean(Prefs.LOCK_ACTIONS, on).apply();
                    }
                }), null);
        content.addView(lockCard);

        content.addView(heading("Gestures"));
        LinearLayout gestureCard = Ui.card(this, dark);
        addRow(gestureCard, Ui.row(this, "Swipe up", "Open all apps", dark,
                Ui.chevron(this, dark)), new Runnable() {
            @Override public void run() { gesturePage(); }
        });
        content.addView(gestureCard);

        content.addView(heading("About"));
        LinearLayout aboutCard = Ui.card(this, dark);
        addRow(aboutCard, Ui.row(this, "Launcher settings", "Icons, gestures and wallpaper",
                dark, Ui.chevron(this, dark)), new Runnable() {
            @Override public void run() { aboutPage(); }
        });
        Ui.divider(this, aboutCard, dark);
        addRow(aboutCard, Ui.row(this, "Default home app", "Choose HyperIOS as the home app",
                dark, Ui.chevron(this, dark)), new Runnable() {
            @Override public void run() { openHomeSettings(); }
        });
        content.addView(aboutCard);

        page("Settings", false, content);
    }

    private TextView heading(String s) {
        return Ui.header(this, s, dark);
    }

    // ------------------------------------------------------------ sub pages

    private void gridPage() {
        LinearLayout content = Ui.vbox(this);
        content.addView(heading("App grid"));
        LinearLayout card = Ui.card(this, dark);
        final int[][] sizes = { { 4, 5 }, { 4, 6 }, { 5, 5 }, { 5, 6 } };
        for (int i = 0; i < sizes.length; i++) {
            final int cols = sizes[i][0], rows = sizes[i][1];
            boolean selected = cols == Prefs.cols(this) && rows == Prefs.rows(this);
            LinearLayout row = Ui.row(this, cols + " x " + rows, null, dark, Ui.check(this, selected));
            addRow(card, row, new Runnable() {
                @Override public void run() {
                    Prefs.get(SettingsActivity.this).edit()
                            .putInt(Prefs.GRID_COLS, cols)
                            .putInt(Prefs.GRID_ROWS, rows).apply();
                    rerun();
                }
            });
            if (i < sizes.length - 1) Ui.divider(this, card, dark);
        }
        content.addView(card);
        page("Home grid", true, content);
    }

    private void iconPage() {
        LinearLayout content = Ui.vbox(this);
        content.addView(heading("Icon shape"));
        LinearLayout card = Ui.card(this, dark);
        final String[] values = { Prefs.STYLE_IOS, Prefs.STYLE_CIRCLE, Prefs.STYLE_ORIGINAL };
        final String[] labels = { "iOS squircle", "Circle", "Original icon" };
        final String[] notes = { "Full iOS style mask", "Round mask", "Keep the app icon" };
        for (int i = 0; i < values.length; i++) {
            boolean selected = values[i].equals(Prefs.iconStyle(this));
            LinearLayout row = Ui.row(this, labels[i], notes[i], dark, Ui.check(this, selected));
            final String value = values[i];
            addRow(card, row, new Runnable() {
                @Override public void run() {
                    Prefs.get(SettingsActivity.this).edit()
                            .putString(Prefs.ICON_STYLE, value).apply();
                    rerun();
                }
            });
            if (i < values.length - 1) Ui.divider(this, card, dark);
        }
        content.addView(card);
        page("Icon shape", true, content);
    }

    private void iconSizePage() {
        LinearLayout content = Ui.vbox(this);
        content.addView(heading("Icon size"));
        LinearLayout card = Ui.card(this, dark);
        final String[] labels = { "Small", "Normal", "Large" };
        final String[] notes = { "50 dp", "58 dp", "66 dp" };
        for (int i = 0; i < labels.length; i++) {
            boolean selected = i == Prefs.iconSize(this);
            LinearLayout row = Ui.row(this, labels[i], notes[i], dark, Ui.check(this, selected));
            final int value = i;
            addRow(card, row, new Runnable() {
                @Override public void run() {
                    Prefs.get(SettingsActivity.this).edit()
                            .putInt(Prefs.ICON_SIZE, value).apply();
                    rerun();
                }
            });
            if (i < labels.length - 1) Ui.divider(this, card, dark);
        }
        content.addView(card);
        page("Icon size", true, content);
    }

    private void hiddenPage() {
        LinearLayout content = Ui.vbox(this);
        content.addView(heading("Hidden apps"));
        LinearLayout card = Ui.card(this, dark);
        java.util.Set<String> hidden = Apps.hidden(this);
        java.util.List<Apps.Entry> all = Apps.load(this);
        int shownRows = 0;
        for (final Apps.Entry e : all) {
            final boolean isHidden = hidden.contains(e.pkg);
            android.widget.Switch sw = Ui.toggle(this, isHidden);
            sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
                    Apps.setHidden(SettingsActivity.this, e.pkg, on);
                }
            });
            LinearLayout row = Ui.row(this, e.label, isHidden ? "Hidden" : e.pkg, dark, sw);
            if (shownRows > 0) Ui.divider(this, card, dark);
            card.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            shownRows++;
        }
        content.addView(card);

        TextView note = Ui.text(this,
                "A hidden app is removed from the home screen, the drawer and the dock."
                        + " Turn the switch off to show it again.",
                12.5f, subColor());
        note.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), 0);
        content.addView(note);
        page("Hidden apps", true, content);
    }

    private void wallpaperPage() {
        LinearLayout content = Ui.vbox(this);
        content.addView(heading("Wallpaper"));
        LinearLayout card = Ui.card(this, dark);
        for (int i = 0; i < Wallpaper.NAMES.length; i++) {
            final String key = Wallpaper.NAMES[i];
            boolean selected = key.equals(Prefs.wallpaper(this));
            LinearLayout row = Ui.row(this, Wallpaper.label(key), null, dark,
                    Ui.check(this, selected));
            addRow(card, row, new Runnable() {
                @Override public void run() {
                    Prefs.get(SettingsActivity.this).edit()
                            .putString(Prefs.WALLPAPER, key).apply();
                    rerun();
                }
            });
            if (i < Wallpaper.NAMES.length - 1) Ui.divider(this, card, dark);
        }
        content.addView(card);
        page("Wallpaper", true, content);
    }

    private void lockPage() {
        LinearLayout content = Ui.vbox(this);
        content.addView(heading("Clock style"));
        LinearLayout clockCard = Ui.card(this, dark);
        final String[] values = { Prefs.LOCK_BIG, Prefs.LOCK_STACK, Prefs.LOCK_MINIMAL };
        final String[] labels = { "HyperOS big", "Stacked", "Minimal" };
        final String[] notes = { "Large time on the left", "Hour over minute", "Small and centered" };
        for (int i = 0; i < values.length; i++) {
            boolean selected = values[i].equals(Prefs.lockStyle(this));
            LinearLayout row = Ui.row(this, labels[i], notes[i], dark, Ui.check(this, selected));
            final String value = values[i];
            addRow(clockCard, row, new Runnable() {
                @Override public void run() {
                    Prefs.get(SettingsActivity.this).edit()
                            .putString(Prefs.LOCK_STYLE, value).apply();
                    rerun();
                }
            });
            if (i < values.length - 1) Ui.divider(this, clockCard, dark);
        }
        content.addView(clockCard);

        content.addView(heading("Content"));
        LinearLayout contentCard = Ui.card(this, dark);
        String greeting = Prefs.lockGreeting(this);
        addRow(contentCard, Ui.row(this, "Greeting",
                TextUtils.isEmpty(greeting) ? "Follows the time of day" : greeting,
                dark, Ui.chevron(this, dark)), new Runnable() {
            @Override public void run() { greetingDialog(); }
        });
        Ui.divider(this, contentCard, dark);
        addRow(contentCard, switchRow("Date", "Show the day and the date",
                Prefs.lockDate(this), new Toggle() {
                    @Override public void set(boolean on) {
                        Prefs.get(SettingsActivity.this).edit()
                                .putBoolean(Prefs.LOCK_DATE, on).apply();
                    }
                }), null);
        Ui.divider(this, contentCard, dark);
        addRow(contentCard, switchRow("Quick actions", "Torch, camera and phone",
                Prefs.lockActions(this), new Toggle() {
                    @Override public void set(boolean on) {
                        Prefs.get(SettingsActivity.this).edit()
                                .putBoolean(Prefs.LOCK_ACTIONS, on).apply();
                    }
                }), null);
        content.addView(contentCard);

        content.addView(heading("Preview"));
        LinearLayout previewCard = Ui.card(this, dark);
        addRow(previewCard, Ui.row(this, "Show lock screen", "Full screen preview",
                dark, Ui.chevron(this, dark)), new Runnable() {
            @Override public void run() {
                startActivity(new Intent(SettingsActivity.this, LockActivity.class));
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            }
        });
        content.addView(previewCard);

        TextView note = Ui.text(this,
                "Android does not let a normal app replace the system lock screen. "
                        + "This HyperIOS lock screen opens from the widget page and from here.",
                12.5f, subColor());
        note.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), 0);
        content.addView(note);
        page("Lock screen", true, content);
    }

    private void greetingDialog() {
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setText(Prefs.lockGreeting(this));
        input.setHint("Good morning, afternoon or evening");
        input.setPadding(Ui.dp(this, 24), Ui.dp(this, 12), Ui.dp(this, 24), Ui.dp(this, 4));
        new AlertDialog.Builder(this)
                .setTitle("Greeting")
                .setView(input)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        Prefs.get(SettingsActivity.this).edit()
                                .putString(Prefs.LOCK_GREETING, input.getText().toString().trim())
                                .apply();
                        rerun();
                    }
                })
                .setNeutralButton("Automatic", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        Prefs.get(SettingsActivity.this).edit()
                                .putString(Prefs.LOCK_GREETING, "").apply();
                        rerun();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void gesturePage() {
        LinearLayout content = Ui.vbox(this);
        content.addView(heading("HyperOS gestures"));
        LinearLayout card = Ui.card(this, dark);
        addRow(card, switchRow("Swipe up", "Open all apps", Prefs.gestureUp(this),
                new Toggle() {
                    @Override public void set(boolean on) {
                        Prefs.get(SettingsActivity.this).edit()
                                .putBoolean(Prefs.GESTURE_UP, on).apply();
                    }
                }), null);
        Ui.divider(this, card, dark);
        addRow(card, switchRow("Swipe down", "Open the notification panel",
                Prefs.gestureDown(this), new Toggle() {
                    @Override public void set(boolean on) {
                        Prefs.get(SettingsActivity.this).edit()
                                .putBoolean(Prefs.GESTURE_DOWN, on).apply();
                    }
                }), null);
        Ui.divider(this, card, dark);
        addRow(card, switchRow("Edge swipe", "Swipe from the screen edge to go back",
                Prefs.gestureEdge(this), new Toggle() {
                    @Override public void set(boolean on) {
                        Prefs.get(SettingsActivity.this).edit()
                                .putBoolean(Prefs.GESTURE_EDGE, on).apply();
                        root.edgeEnabled = on;
                    }
                }), null);
        content.addView(card);

        TextView note = Ui.text(this,
                "Android shows recent apps with its own system gesture. "
                        + "Swipe up from the bottom of the screen and hold to open recents.",
                12.5f, subColor());
        note.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), 0);
        content.addView(note);
        page("Gestures", true, content);
    }

    private void aboutPage() {
        LinearLayout content = Ui.vbox(this);
        content.addView(heading("About"));
        LinearLayout card = Ui.card(this, dark);
        card.addView(Ui.row(this, "Version", BuildConfig.VERSION_NAME, dark, null));
        Ui.divider(this, card, dark);
        card.addView(Ui.row(this, "Minimum Android", "Android 14 (API 34)", dark, null));
        Ui.divider(this, card, dark);
        card.addView(Ui.row(this, "Package", "com.hyperios.launcher", dark, null));
        content.addView(card);

        TextView note = Ui.text(this,
                "Icons follow the iOS squircle. Settings follow One UI. "
                        + "Gestures follow HyperOS.",
                12.5f, subColor());
        note.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), 0);
        content.addView(note);
        page("About", true, content);
    }

    // ------------------------------------------------------------ helpers

    private interface Toggle {
        void set(boolean on);
    }

    private LinearLayout switchRow(String title, String summary, boolean on, final Toggle t) {
        final boolean[] state = { on };
        android.widget.Switch sw = Ui.toggle(this, on);
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                state[0] = isChecked;
                t.set(isChecked);
            }
        });
        return Ui.row(this, title, summary, dark, sw);
    }

    private void addRow(LinearLayout card, final LinearLayout row, final Runnable action) {
        if (action != null) {
            Ui.clickable(row);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { action.run(); }
            });
        }
        card.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void rerun() {
        Runnable top = nav.peek();
        if (top != null) top.run();
    }

    private String iconSizeLabel(int value) {
        if (value == 0) return "Small";
        if (value == 2) return "Large";
        return "Normal";
    }

    private String lockStyleLabel(String value) {
        if (Prefs.LOCK_STACK.equals(value)) return "Stacked";
        if (Prefs.LOCK_MINIMAL.equals(value)) return "Minimal";
        return "HyperOS big";
    }

    private String iconLabel(String value) {
        if (Prefs.STYLE_CIRCLE.equals(value)) return "Circle";
        if (Prefs.STYLE_ORIGINAL.equals(value)) return "Original icon";
        return "iOS squircle";
    }

    private void openHomeSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception ex) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {
            }
        }
    }

    @Override public void onBackPressed() {
        back();
    }

    @Override public void onSwipeUp() {}

    @Override public void onSwipeDown() {}

    @Override public void onSwipeLeft() {}

    @Override public void onSwipeRight() {}

    @Override public void onDoubleTap() {}

    @Override public void onEdgeBack() { back(); }
}
