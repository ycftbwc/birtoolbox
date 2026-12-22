package com.birtoolbox;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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
    private String selectedCat = "All";

    interface ToolOpener {
        View build(MainActivity a, LinearLayout body);
    }

    interface ActivityResultCb {
        void onResult(int reqCode, int resCode, Intent data);
    }

    private ActivityResultCb resultCb;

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
        // Proper edge-to-edge WindowInsets handling for Android 15/16
        root.setOnApplyWindowInsetsListener((v, wi) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets in = wi.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(in.left, in.top, in.right, in.bottom);
            } else {
                v.setPadding(wi.getSystemWindowInsetLeft(), wi.getSystemWindowInsetTop(),
                    wi.getSystemWindowInsetRight(), wi.getSystemWindowInsetBottom());
            }
            return wi;
        });
        setContentView(root);
        showHome();
    }

    private void registerTools() {
        // Core Phone Replacement Apps
        tools.add(new ToolEntry("Core", "📷", "Camera", ToolsApps::camera));
        tools.add(new ToolEntry("Core", "🖼", "Gallery", ToolsApps::gallery));
        tools.add(new ToolEntry("Core", "👤", "Contacts", ToolsApps::contacts));
        tools.add(new ToolEntry("Core", "🎵", "Music", ToolsApps::musicPlayer));
        tools.add(new ToolEntry("Core", "🎬", "Video", ToolsApps::videoPlayer));
        tools.add(new ToolEntry("Core", "📕", "PDF Reader", ToolsApps::pdfReader));
        tools.add(new ToolEntry("Core", "🎨", "Paint", ToolsApps::paint));
        tools.add(new ToolEntry("Core", "🆘", "Safety / ICE", ToolsApps::safetyIce));
        tools.add(new ToolEntry("Core", "🗣", "Read Aloud", ToolsApps::ttsTool));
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
        // Optics & Light
        tools.add(new ToolEntry("Optics", "🔦", "Flashlight", ToolsOptics::flashlight));
        tools.add(new ToolEntry("Optics", "🔍", "Magnifier", ToolsOptics::magnifier));
        tools.add(new ToolEntry("Optics", "🪞", "Mirror", ToolsOptics::mirror));
        tools.add(new ToolEntry("Optics", "📄", "Doc Scan", ToolsApps::docScanner));
        tools.add(new ToolEntry("Optics", "💧", "Color Pick", ToolsOptics::colorPicker));
        tools.add(new ToolEntry("Optics", "▣", "QR Gen", ToolsOptics::qrGenerator));
        // Audio, Files & System
        tools.add(new ToolEntry("System", "🎙", "Recorder", ToolsMediaDevice::recorder));
        tools.add(new ToolEntry("System", "♪", "Tone/Metro", ToolsMediaDevice::toneMetronome));
        tools.add(new ToolEntry("System", "📁", "Files", ToolsMediaDevice::fileManager));
        tools.add(new ToolEntry("System", "ℹ", "Device Info", ToolsMediaDevice::deviceInfo));
    }

    void setExitHook(Runnable r) { this.onExit = r; }
    void setActivityResultCb(ActivityResultCb cb) { this.resultCb = cb; }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (resultCb != null) resultCb.onResult(req, res, data);
    }

    private void runExitHook() {
        resultCb = null;
        if (onExit != null) {
            try { onExit.run(); } catch (Exception ignored) {}
            onExit = null;
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (currentTool != null && resultCb == null) runExitHook();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (currentTool != null) showHome();
        else super.onBackPressed();
    }

    void showHome() {
        runExitHook();
        currentTool = null;
        root.removeAllViews();

        LinearLayout outer = col(this, 0);
        outer.setPadding(dp(12), dp(12), dp(12), dp(8));

        LinearLayout hdr = row(this, 8);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.addView(tv(this, "BirToolbox", 22, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView badge = tv(this, tools.size() + " offline", 11, ACCENT, true);
        badge.setBackground(roundRect(0xFF0C4A6E, 12));
        badge.setPadding(dp(8), dp(4), dp(8), dp(4));
        hdr.addView(badge);
        outer.addView(hdr);

        EditText search = input(this, "Search " + tools.size() + " tools…");
        LinearLayout.LayoutParams slp = lp(-1, -2);
        slp.topMargin = dp(8);
        slp.bottomMargin = dp(6);
        outer.addView(search, slp);

        // Category filter chips
        Set<String> cats = new LinkedHashSet<>();
        cats.add("All");
        for (ToolEntry t : tools) cats.add(t.cat);
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = row(this, 6);
        chipRow.setPadding(0, dp(2), 0, dp(6));
        hsv.addView(chipRow);
        outer.addView(hsv);

        ScrollView sv = new ScrollView(this);
        LinearLayout list = col(this, 8);
        sv.addView(list);
        outer.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = () -> {
            chipRow.removeAllViews();
            for (String ct : cats) {
                boolean active = ct.equals(selectedCat);
                TextView chip = tv(this, ct, 12, active ? BG : TEXT, active);
                chip.setBackground(roundRect(active ? ACCENT : CARD, 12));
                chip.setPadding(dp(12), dp(6), dp(12), dp(6));
                chip.setOnClickListener(v -> { selectedCat = ct; renderRef[0].run(); });
                chipRow.addView(chip);
            }

            list.removeAllViews();
            String q = search.getText().toString().trim().toLowerCase();
            String lastCat = "";
            GridLayout grid = null;
            for (ToolEntry t : tools) {
                if (!selectedCat.equals("All") && !t.cat.equals(selectedCat)) continue;
                if (!q.isEmpty() && !t.name.toLowerCase().contains(q) && !t.cat.toLowerCase().contains(q)) continue;
                if (!t.cat.equals(lastCat)) {
                    lastCat = t.cat;
                    TextView ct = tv(this, t.cat.toUpperCase(), 11, MUTED, true);
                    ct.setPadding(dp(4), dp(6), 0, dp(2));
                    list.addView(ct);
                    grid = new GridLayout(this);
                    grid.setColumnCount(3);
                    list.addView(grid, new LinearLayout.LayoutParams(-1, -2));
                }
                LinearLayout tile = col(this, 4);
                tile.setGravity(Gravity.CENTER);
                tile.setBackground(roundRect(CARD, 14));
                tile.setPadding(dp(6), dp(12), dp(6), dp(10));
                tile.addView(tv(this, t.icon, 23, TEXT, false));
                TextView nt = tv(this, t.name, 11.5f, TEXT, false);
                nt.setGravity(Gravity.CENTER);
                nt.setMaxLines(1);
                nt.setEllipsize(TextUtils.TruncateAt.END);
                tile.addView(nt);
                tile.setOnClickListener(v -> openTool(t));

                GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
                glp.width = 0; glp.height = -2;
                glp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                glp.setMargins(dp(3), dp(3), dp(3), dp(3));
                grid.addView(tile, glp);
            }
        };
        search.addTextChangedListener(new SimpleWatcher(s -> renderRef[0].run()));
        renderRef[0].run();
        root.addView(outer);
    }

    void openTool(ToolEntry t) {
        openCustom(t.icon + " " + t.name, t.opener);
    }

    void openCustom(String title, ToolOpener opener) {
        runExitHook();
        currentTool = title;
        root.removeAllViews();

        LinearLayout outer = col(this, 0);
        LinearLayout bar = row(this, 8);
        bar.setBackgroundColor(CARD);
        bar.setPadding(dp(8), dp(8), dp(12), dp(8));
        bar.setGravity(Gravity.CENTER_VERTICAL);

        Button back = btn(this, "←", CARD2, TEXT);
        bar.addView(back, lp(dp(44), dp(36)));
        back.setOnClickListener(v -> showHome());
        bar.addView(tv(this, title, 17, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        outer.addView(bar, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout body = col(this, 10);
        body.setPadding(dp(12), dp(10), dp(12), dp(16));
        View content = opener.build(this, body);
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

    static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    static LinearLayout.LayoutParams weight(float w) { return new LinearLayout.LayoutParams(0, -2, w); }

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
        e.setPadding(a.dp(12), a.dp(9), a.dp(12), a.dp(9));
        return e;
    }

    static Button btn(MainActivity a, String label, int bg, int fg) {
        Button b = new Button(a);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(fg);
        b.setTextSize(13.5f);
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
