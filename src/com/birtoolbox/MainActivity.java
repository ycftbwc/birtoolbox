package com.birtoolbox;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    static final int BG = 0xFF0B1120;
    static final int CARD = 0xFF151F32;
    static final int CARD2 = 0xFF1E293B;
    static final int ACCENT = 0xFF38BDF8;
    static final int ACCENT2 = 0xFF22C55E;
    static final int WARN = 0xFFF59E0B;
    static final int DANGER = 0xFFEF4444;
    static final int TEXT = 0xFFF1F5F9;
    static final int MUTED = 0xFF94A3B8;

    private FrameLayout root;
    private Runnable onExit;
    private String currentTool;

    interface ToolOpener {
        View build(MainActivity a, LinearLayout body);
    }

    static class ToolEntry {
        final String cat, icon, name;
        final ToolOpener opener;
        ToolEntry(String cat, String icon, String name, ToolOpener opener) {
            this.cat = cat; this.icon = icon; this.name = name; this.opener = opener;
        }
    }

    private final List<ToolEntry> tools = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);

        registerTools();
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        setContentView(root);
        showHome();
    }

    private void registerTools() {
        // Math & Finance
        tools.add(new ToolEntry("Math", "🧮", "Calculator", ToolsMath::calculator));
        tools.add(new ToolEntry("Math", "⇄", "Units", ToolsMath::unitConverter));
        tools.add(new ToolEntry("Math", "0x", "Bases", ToolsMath::baseConverter));
        tools.add(new ToolEntry("Math", "％", "Finance", ToolsMath::financeCalc));
        tools.add(new ToolEntry("Math", "♥", "BMI / Age", ToolsMath::healthCalc));
        tools.add(new ToolEntry("Math", "🎲", "Random", ToolsMath::randomTool));
        // Time & Date
        tools.add(new ToolEntry("Time", "🌐", "World Clock", ToolsTime::worldClock));
        tools.add(new ToolEntry("Time", "⏰", "Alarms", ToolsTime::alarms));
        tools.add(new ToolEntry("Time", "⏱", "Stopwatch", ToolsTime::stopwatch));
        tools.add(new ToolEntry("Time", "⏳", "Timer", ToolsTime::timer));
        tools.add(new ToolEntry("Time", "📅", "Calendar", ToolsTime::calendar));
        // Productivity & Security
        tools.add(new ToolEntry("Notes", "📝", "Notes", ToolsProductivity::notes));
        tools.add(new ToolEntry("Notes", "☑", "Checklist", ToolsProductivity::checklist));
        tools.add(new ToolEntry("Notes", "🔑", "Passwords", ToolsProductivity::passwords));
        tools.add(new ToolEntry("Notes", "Aa", "Text Tools", ToolsProductivity::textTools));
        // Sensors & Measure
        tools.add(new ToolEntry("Measure", "🧭", "Compass", ToolsSensors::compass));
        tools.add(new ToolEntry("Measure", "⚖", "Level", ToolsSensors::level));
        tools.add(new ToolEntry("Measure", "📏", "Ruler", ToolsSensors::ruler));
        tools.add(new ToolEntry("Measure", "🔊", "dB Meter", ToolsSensors::soundMeter));
        tools.add(new ToolEntry("Measure", "☀", "Lux Meter", ToolsSensors::lightMeter));
        tools.add(new ToolEntry("Measure", "🧲", "Metal", ToolsSensors::metalDetector));
        tools.add(new ToolEntry("Measure", "👣", "Steps", ToolsSensors::stepCounter));
        tools.add(new ToolEntry("Measure", "⛰", "Altimeter", ToolsSensors::altimeter));
        // Optics & Camera
        tools.add(new ToolEntry("Optics", "🔦", "Flashlight", ToolsOptics::flashlight));
        tools.add(new ToolEntry("Optics", "🔍", "Magnifier", ToolsOptics::magnifier));
        tools.add(new ToolEntry("Optics", "🪞", "Mirror", ToolsOptics::mirror));
        tools.add(new ToolEntry("Optics", "🎨", "Color Pick", ToolsOptics::colorPicker));
        tools.add(new ToolEntry("Optics", "▣", "QR Gen", ToolsOptics::qrGenerator));
        // Audio, Files & System
        tools.add(new ToolEntry("System", "🎙", "Recorder", ToolsMediaDevice::recorder));
        tools.add(new ToolEntry("System", "♪", "Tone/Metro", ToolsMediaDevice::toneMetronome));
        tools.add(new ToolEntry("System", "📁", "Files", ToolsMediaDevice::fileManager));
        tools.add(new ToolEntry("System", "ℹ", "Device Info", ToolsMediaDevice::deviceInfo));
    }

    void setExitHook(Runnable r) {
        this.onExit = r;
    }

    private void runExitHook() {
        if (onExit != null) {
            try { onExit.run(); } catch (Exception ignored) {}
            onExit = null;
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (currentTool != null) runExitHook();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (currentTool != null) {
            showHome();
        } else {
            super.onBackPressed();
        }
    }

    void showHome() {
        runExitHook();
        currentTool = null;
        root.removeAllViews();

        LinearLayout outer = col(this, 0);
        outer.setPadding(dp(12), dp(14), dp(12), dp(10));

        LinearLayout hdr = row(this, 8);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = tv(this, "BirToolbox", 22, TEXT, true);
        hdr.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView badge = tv(this, tools.size() + " offline", 11, ACCENT, true);
        badge.setBackground(roundRect(0xFF0C4A6E, 12));
        badge.setPadding(dp(8), dp(4), dp(8), dp(4));
        hdr.addView(badge);
        outer.addView(hdr);

        EditText search = input(this, "Filter tools…");
        LinearLayout.LayoutParams slp = lp(-1, -2);
        slp.topMargin = dp(10);
        slp.bottomMargin = dp(8);
        outer.addView(search, slp);

        ScrollView sv = new ScrollView(this);
        LinearLayout list = col(this, 10);
        sv.addView(list);
        outer.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        final Runnable render = () -> {
            list.removeAllViews();
            String q = search.getText().toString().trim().toLowerCase();
            String lastCat = "";
            GridLayout grid = null;
            int cols = 3;
            for (ToolEntry t : tools) {
                if (!q.isEmpty() && !t.name.toLowerCase().contains(q) && !t.cat.toLowerCase().contains(q)) continue;
                if (!t.cat.equals(lastCat)) {
                    lastCat = t.cat;
                    TextView ct = tv(this, t.cat.toUpperCase(), 11, MUTED, true);
                    ct.setPadding(dp(4), dp(6), 0, dp(2));
                    list.addView(ct);
                    grid = new GridLayout(this);
                    grid.setColumnCount(cols);
                    list.addView(grid, new LinearLayout.LayoutParams(-1, -2));
                }
                LinearLayout tile = col(this, 4);
                tile.setGravity(Gravity.CENTER);
                tile.setBackground(roundRect(CARD, 14));
                tile.setPadding(dp(8), dp(14), dp(8), dp(12));
                tile.addView(tv(this, t.icon, 24, TEXT, false));
                TextView nt = tv(this, t.name, 12, TEXT, false);
                nt.setGravity(Gravity.CENTER);
                nt.setMaxLines(1);
                nt.setEllipsize(TextUtils.TruncateAt.END);
                tile.addView(nt);
                tile.setOnClickListener(v -> openTool(t));

                GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
                glp.width = 0;
                glp.height = -2;
                glp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                glp.setMargins(dp(4), dp(4), dp(4), dp(4));
                grid.addView(tile, glp);
            }
        };
        search.addTextChangedListener(new SimpleWatcher(s -> render.run()));
        render.run();
        root.addView(outer);
    }

    void openTool(ToolEntry t) {
        runExitHook();
        currentTool = t.name;
        root.removeAllViews();

        LinearLayout outer = col(this, 0);
        LinearLayout bar = row(this, 8);
        bar.setBackgroundColor(CARD);
        bar.setPadding(dp(8), dp(10), dp(12), dp(10));
        bar.setGravity(Gravity.CENTER_VERTICAL);

        Button back = btn(this, "←", CARD2, TEXT);
        LinearLayout.LayoutParams blp = lp(dp(44), dp(36));
        bar.addView(back, blp);
        back.setOnClickListener(v -> showHome());

        bar.addView(tv(this, t.icon + " " + t.name, 18, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        outer.addView(bar, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout body = col(this, 10);
        body.setPadding(dp(12), dp(12), dp(12), dp(16));
        View content = t.opener.build(this, body);
        if (content != null) {
            outer.addView(content, new LinearLayout.LayoutParams(-1, 0, 1f));
        } else {
            ScrollView sv = new ScrollView(this);
            sv.addView(body);
            outer.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        }
        root.addView(outer);
    }

    boolean needPerm(String perm, int code) {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{perm}, code);
            toast("Grant permission and reopen tool");
            return true;
        }
        return false;
    }

    SharedPreferences prefs(String name) {
        return getSharedPreferences("bt_" + name, Context.MODE_PRIVATE);
    }

    void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_SHORT).show();
    }

    int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, -2, w);
    }

    static GradientDrawable roundRect(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusDp * 2.5f);
        return g;
    }

    static LinearLayout col(Context c, int gapDp) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        if (gapDp > 0) {
            GradientDrawable d = new GradientDrawable();
            d.setSize(0, Math.round(gapDp * c.getResources().getDisplayMetrics().density));
            d.setColor(Color.TRANSPARENT);
            l.setDividerDrawable(d);
            l.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        }
        return l;
    }

    static LinearLayout row(Context c, int gapDp) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        if (gapDp > 0) {
            GradientDrawable d = new GradientDrawable();
            d.setSize(Math.round(gapDp * c.getResources().getDisplayMetrics().density), 0);
            d.setColor(Color.TRANSPARENT);
            l.setDividerDrawable(d);
            l.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        }
        return l;
    }

    static LinearLayout card(MainActivity a) {
        LinearLayout l = col(a, 8);
        l.setBackground(roundRect(CARD, 14));
        l.setPadding(a.dp(12), a.dp(12), a.dp(12), a.dp(12));
        return l;
    }

    static TextView tv(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static TextView mono(Context c, String s, float sp, int color) {
        TextView t = tv(c, s, sp, color, false);
        t.setTypeface(Typeface.MONOSPACE);
        return t;
    }

    static EditText input(MainActivity a, String hint) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setHintTextColor(MUTED);
        e.setTextColor(TEXT);
        e.setTextSize(15);
        e.setBackground(roundRect(CARD2, 10));
        e.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(10));
        return e;
    }

    static Button btn(MainActivity a, String label, int bg, int fg) {
        Button b = new Button(a);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(fg);
        b.setTextSize(14);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(roundRect(bg, 10));
        b.setMinimumHeight(0);
        b.setMinimumWidth(0);
        b.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8));
        return b;
    }

    static class SimpleWatcher implements android.text.TextWatcher {
        interface Cb { void changed(String s); }
        final Cb cb;
        SimpleWatcher(Cb cb) { this.cb = cb; }
        public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
        public void onTextChanged(CharSequence s, int st, int b, int c) {}
        public void afterTextChanged(android.text.Editable e) { cb.changed(e.toString()); }
    }
}
