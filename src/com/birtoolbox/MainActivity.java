package com.birtoolbox;

import android.app.*;
import android.content.*;
import android.content.ClipboardManager;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.*;
import android.hardware.camera2.*;
import android.media.*;
import android.net.Uri;
import android.nfc.NfcAdapter;
import android.os.*;
import android.provider.MediaStore;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.*;

public class MainActivity extends Activity {
    static final int BG = 0xFF0B1120, CARD = 0xFF151F32, CARD2 = 0xFF1E293B, ACC = 0xFF38BDF8,
        OK = 0xFF22C55E, WARN = 0xFFF59E0B, ERR = 0xFFEF4444, TXT = 0xFFF1F5F9, MUT = 0xFF94A3B8;
    private FrameLayout root;
    private final List<Runnable> exits = new ArrayList<>();
    private String curTool, selCat = "All";
    private ActivityResultCb resCb;
    private Consumer<Intent> nfcCb;
    private NfcAdapter nfc;
    static Runnable recReady;
    interface ToolOpener { View build(MainActivity a, LinearLayout body); }
    interface ActivityResultCb { void onResult(int req, int res, Intent d); }
    interface PcmGen { void fill(short[] buf, int sr); }
    static final String[] TOOLS = {
        "Comm|📞|Phone","Comm|💬|Messages","Comm|👤|Contacts","Comm|✉|Mail","Comm|·−|Morse",
        "Media|📷|Camera","Media|🖼|Gallery","Media|🎵|Music","Media|🎬|Video","Media|🎙|Podcasts","Media|⏺|Recorder","Media|📕|Books/PDF","Media|🎨|Paint","Media|📹|Screen Rec","Media|〰|Sounds",
        "Work|📝|Notes","Work|☑|Reminders","Work|📓|Journal","Work|📅|Calendar","Work|📁|Files","Work|🔑|Passwords","Work|🌐|Translate","Work|🗣|Read Aloud","Work|Aa|Text Tools",
        "Clock|🕒|World Clock","Clock|⏰|Alarms","Clock|⏱|Stopwatch","Clock|⏳|Timer",
        "Finance|🧮|Calculator","Finance|⇄|Units","Finance|💱|Currency","Finance|％|Finance","Finance|💳|Wallet","Finance|📈|Portfolio","Finance|0x|Bases/RNG",
        "Nav|🗺|Maps/GPS","Nav|⛅|Weather","Nav|🧭|Compass","Nav|⚖|Level/Trig","Nav|📏|Ruler","Nav|⛰|Altimeter","Nav|🔊|dB Meter","Nav|☀|Lux Meter","Nav|🧲|Metal","Nav|📡|Sensor Lab",
        "Health|💓|Heart Rate","Health|♥|Health Hub","Health|🏋|Workout","Health|🧘|Breathe","Health|🆘|Safety/ICE","Health|📍|Find My",
        "Tools|📄|Doc Scan","Tools|🔍|Magnifier","Tools|🪞|Mirror","Tools|📷|Code Scan","Tools|🔦|Flashlight","Tools|▣|QR/Barcode","Tools|💧|Color Pick","Tools|📺|IR Remote","Tools|📶|NFC Reader","Tools|⚙|Controls","Tools|🛡|Device Care","Tools|⚡|Shortcuts","Tools|ℹ|LAN & Tips"
    };
    private static View dispatch(int i, MainActivity a, LinearLayout b) {
        switch (i) {
            case 0: return T1.phone(a,b); case 1: return T1.messages(a,b); case 2: return T1.contacts(a,b); case 3: return T1.mail(a,b); case 4: return T1.morse(a,b);
            case 5: return camView(a,0); case 6: return T1.gallery(a,b); case 7: return T1.music(a,b); case 8: return T1.video(a,b); case 9: return T1.podcasts(a,b);
            case 10: return T1.recorder(a,b); case 11: return T1.books(a,b); case 12: return T1.paint(a,b); case 13: return T1.screenRec(a,b); case 14: return T1.sounds(a,b);
            case 15: return T1.notes(a,b); case 16: return T1.reminders(a,b); case 17: return T1.journal(a,b); case 18: return T1.calendar(a,b); case 19: return T1.files(a,b);
            case 20: return T1.passwords(a,b); case 21: return T1.translate(a,b); case 22: return T1.tts(a,b); case 23: return T1.textTools(a,b);
            case 24: return T2.worldClock(a,b); case 25: return T2.alarms(a,b); case 26: return T2.stopwatch(a,b); case 27: return T2.timer(a,b);
            case 28: return T2.calculator(a,b); case 29: return T2.units(a,b); case 30: return T2.currency(a,b); case 31: return T2.finance(a,b);
            case 32: return T2.wallet(a,b); case 33: return T2.portfolio(a,b); case 34: return T2.basesRandom(a,b);
            case 35: return T2.mapsGps(a,b); case 36: return T2.weather(a,b); case 37: return T2.compass(a,b); case 38: return T2.level(a,b); case 39: return T2.ruler(a,b);
            case 40: return T2.altimeter(a,b); case 41: return T2.dbMeter(a,b); case 42: return T2.luxMeter(a,b); case 43: return T2.metalDetector(a,b); case 44: return T2.sensorLab(a,b);
            case 45: return camView(a,4); case 46: return T2.healthHub(a,b); case 47: return T2.workout(a,b); case 48: return T2.breathe(a,b); case 49: return T2.safetyIce(a,b); case 50: return T2.findMy(a,b);
            case 51: return camView(a,1); case 52: return camView(a,2); case 53: return camView(a,3); case 54: return camView(a,5);
            case 55: return T2.flashlight(a,b); case 56: return T2.qrBarcode(a,b); case 57: return T2.colorPicker(a,b); case 58: return T2.irRemote(a,b);
            case 59: return T2.nfcReader(a,b); case 60: return T2.controls(a,b); case 61: return T2.deviceCare(a,b); case 62: return T2.shortcuts(a,b);
            default: return T2.lanTips(a,b);
        }
    }
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        nfc = NfcAdapter.getDefaultAdapter(this);
        root = new FrameLayout(this); root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v, wi) -> {
            if (Build.VERSION.SDK_INT >= 30) { Insets in = wi.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime()); v.setPadding(in.left, in.top, in.right, in.bottom); }
            else v.setPadding(wi.getSystemWindowInsetLeft(), wi.getSystemWindowInsetTop(), wi.getSystemWindowInsetRight(), wi.getSystemWindowInsetBottom());
            return wi;
        });
        setContentView(root); showHome();
    }
    void addExit(Runnable r) { exits.add(r); }
    void setRes(ActivityResultCb cb) { resCb = cb; }
    void setNfc(Consumer<Intent> cb) { nfcCb = cb; enableNfc(); }
    private void enableNfc() {
        if (nfcCb != null && nfc != null && nfc.isEnabled()) try {
            nfc.enableForegroundDispatch(this, PendingIntent.getActivity(this, 0, new Intent(this, getClass()).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0), null, null);
        } catch (Exception ignored) {}
    }
    @Override protected void onResume() { super.onResume(); enableNfc(); }
    @Override protected void onPause() { super.onPause(); if (nfc != null) try { nfc.disableForegroundDispatch(this); } catch (Exception ignored) {} }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); if (nfcCb != null) nfcCb.accept(i); }
    @Override protected void onActivityResult(int q, int r, Intent d) { super.onActivityResult(q, r, d); if (resCb != null) resCb.onResult(q, r, d); }
    @Override protected void onDestroy() { runExits(); super.onDestroy(); }
    @Override @SuppressWarnings("deprecation") public void onBackPressed() { if (curTool != null) showHome(); else super.onBackPressed(); }
    void runExits() { resCb = null; nfcCb = null; for (int i = exits.size() - 1; i >= 0; i--) try { exits.get(i).run(); } catch (Exception ignored) {} exits.clear(); }
    void showHome() {
        runExits(); curTool = null; root.removeAllViews();
        LinearLayout out = col(this, 0); out.setPadding(dp(12), dp(10), dp(12), dp(6));
        LinearLayout hdr = row(this, 8); hdr.setGravity(Gravity.CENTER_VERTICAL); hdr.addView(tv(this, "BirToolbox", 22, TXT, true), wt(1));
        TextView bdg = tv(this, TOOLS.length + " offline", 11, ACC, true); bdg.setBackground(rr(0xFF0C4A6E, 12)); bdg.setPadding(dp(8), dp(4), dp(8), dp(4));
        hdr.addView(bdg); out.addView(hdr);
        EditText srch = et(this, "Search " + TOOLS.length + " offline apps…");
        LinearLayout.LayoutParams slp = lp(-1, -2); slp.topMargin = dp(8); slp.bottomMargin = dp(6); out.addView(srch, slp);
        Set<String> cats = new LinkedHashSet<>(); cats.add("All"); for (String t : TOOLS) cats.add(t.split("\\|")[0]);
        HorizontalScrollView hsv = new HorizontalScrollView(this); hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = row(this, 6); chips.setPadding(0, dp(2), 0, dp(6)); hsv.addView(chips); out.addView(hsv);
        ScrollView sv = new ScrollView(this); LinearLayout list = col(this, 6); sv.addView(list); out.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        Runnable[] ren = new Runnable[1];
        ren[0] = () -> {
            chips.removeAllViews();
            for (String ct : cats) {
                boolean act = ct.equals(selCat); TextView ch = tv(this, ct, 12, act ? BG : TXT, act);
                ch.setBackground(rr(act ? ACC : CARD, 12)); ch.setPadding(dp(11), dp(5), dp(11), dp(5));
                ch.setOnClickListener(v -> { selCat = ct; ren[0].run(); }); chips.addView(ch);
            }
            list.removeAllViews(); String q = srch.getText().toString().trim().toLowerCase(Locale.US), last = ""; GridLayout grid = null;
            for (int i = 0; i < TOOLS.length; i++) {
                final int idx = i; String[] p = TOOLS[i].split("\\|"); String cat = p[0], ico = p[1], nm = p[2];
                if ((!selCat.equals("All") && !cat.equals(selCat)) || (!q.isEmpty() && !nm.toLowerCase(Locale.US).contains(q) && !cat.toLowerCase(Locale.US).contains(q))) continue;
                if (!cat.equals(last)) {
                    last = cat; TextView ct = tv(this, cat.toUpperCase(Locale.US), 11, MUT, true); ct.setPadding(dp(4), dp(6), 0, dp(2)); list.addView(ct);
                    grid = new GridLayout(this); grid.setColumnCount(3); list.addView(grid, lp(-1, -2));
                }
                LinearLayout tile = col(this, 3); tile.setGravity(Gravity.CENTER); tile.setBackground(rr(CARD, 14)); tile.setPadding(dp(6), dp(11), dp(6), dp(9));
                TextView nt = tv(this, nm, 11.5f, TXT, false); nt.setGravity(Gravity.CENTER); nt.setMaxLines(1); nt.setEllipsize(TextUtils.TruncateAt.END);
                addAll(tile, tv(this, ico, 22, TXT, false), nt); tile.setOnClickListener(v -> open(ico + " " + nm, (a, b) -> dispatch(idx, a, b)));
                addGrid(this, grid, tile, -2, 3);
            }
        };
        srch.addTextChangedListener(new SW(s -> ren[0].run())); ren[0].run(); root.addView(out);
    }
    void openByName(String name) { for (int i = 0; i < TOOLS.length; i++) if (TOOLS[i].endsWith("|" + name)) { final int idx = i; String[] p = TOOLS[i].split("\\|"); open(p[1] + " " + p[2], (a, b) -> dispatch(idx, a, b)); return; } }
    void open(String title, ToolOpener fn) {
        runExits(); curTool = title; root.removeAllViews();
        LinearLayout out = col(this, 0), bar = row(this, 8); bar.setBackgroundColor(CARD); bar.setPadding(dp(8), dp(8), dp(12), dp(8)); bar.setGravity(Gravity.CENTER_VERTICAL);
        Button bk = bt(this, "←", CARD2, TXT); bk.setOnClickListener(v -> showHome());
        bar.addView(bk, lp(dp(44), dp(36))); bar.addView(tv(this, title, 17, TXT, true), wt(1)); out.addView(bar, lp(-1, -2));
        LinearLayout body = col(this, 10); body.setPadding(dp(12), dp(10), dp(12), dp(16));
        View c = fn.build(this, body);
        if (c != null) out.addView(c, new LinearLayout.LayoutParams(-1, 0, 1f));
        else { ScrollView sv = new ScrollView(this); sv.addView(body); out.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f)); }
        root.addView(out);
    }
    boolean needPerm(String p, int code) { if (checkSelfPermission(p) != 0) { requestPermissions(new String[]{p}, code); toast("Grant permission & reopen"); return true; } return false; }
    SharedPreferences sp(String n) { return getSharedPreferences("bt_" + n, MODE_PRIVATE); }
    void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }
    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    static LinearLayout.LayoutParams wt(float w) { return new LinearLayout.LayoutParams(0, -2, w); }
    static GradientDrawable rr(int col, float r) { GradientDrawable g = new GradientDrawable(); g.setColor(col); g.setCornerRadius(r * 2.5f); return g; }
    static LinearLayout col(Context c, int gap) { return box(c, 1, gap); }
    static LinearLayout row(Context c, int gap) { return box(c, 0, gap); }
    private static LinearLayout box(Context c, int ori, int gap) {
        LinearLayout l = new LinearLayout(c); l.setOrientation(ori);
        if (gap > 0) { GradientDrawable d = new GradientDrawable(); int px = Math.round(gap * c.getResources().getDisplayMetrics().density); d.setSize(ori == 0 ? px : 0, ori == 1 ? px : 0); d.setColor(0); l.setDividerDrawable(d); l.setShowDividers(2); }
        return l;
    }
    static LinearLayout addAll(LinearLayout p, View... vs) { for (View v : vs) p.addView(v); return p; }
    static LinearLayout rowWt(MainActivity a, View[] vs, float... ws) { LinearLayout r = row(a, 6); for (int i = 0; i < vs.length; i++) r.addView(vs[i], wt(i < ws.length ? ws[i] : 1)); return r; }
    static LinearLayout crd(MainActivity a) { LinearLayout l = col(a, 8); l.setBackground(rr(CARD, 14)); l.setPadding(a.dp(12), a.dp(12), a.dp(12), a.dp(12)); return l; }
    static TextView tv(Context c, String s, float sp, int col, boolean b) { TextView t = new TextView(c); t.setText(s); t.setTextSize(sp); t.setTextColor(col); if (b) t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
    static TextView mo(Context c, String s, float sp, int col) { TextView t = tv(c, s, sp, col, false); t.setTypeface(Typeface.MONOSPACE); return t; }
    static EditText et(MainActivity a, String h) { EditText e = new EditText(a); e.setHint(h); e.setHintTextColor(MUT); e.setTextColor(TXT); e.setTextSize(14.5f); e.setBackground(rr(CARD2, 10)); e.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8)); return e; }
    static EditText num(MainActivity a, String h) { EditText e = et(a, h); e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED); return e; }
    static Button bt(MainActivity a, String l, int bg, int fg) { Button b = new Button(a); b.setText(l); b.setAllCaps(false); b.setTextColor(fg); b.setTextSize(13); b.setTypeface(Typeface.DEFAULT_BOLD); b.setBackground(rr(bg, 10)); b.setMinimumHeight(0); b.setMinimumWidth(0); b.setPadding(a.dp(9), a.dp(7), a.dp(9), a.dp(7)); return b; }
    static void addGrid(MainActivity a, GridLayout g, View v, int hPx, int mDp) { GridLayout.LayoutParams glp = new GridLayout.LayoutParams(); glp.width = 0; glp.height = hPx; glp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f); glp.setMargins(a.dp(mDp), a.dp(mDp), a.dp(mDp), a.dp(mDp)); g.addView(v, glp); }
    static SeekBar sld(MainActivity a, int max, int cur, IntConsumer cb) {
        SeekBar s = new SeekBar(a); s.setMax(max); s.setProgress(cur);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { public void onProgressChanged(SeekBar x, int p, boolean u) { cb.accept(p); } public void onStartTrackingTouch(SeekBar x) {} public void onStopTrackingTouch(SeekBar x) {} });
        return s;
    }
    static Spinner spin(MainActivity a, String[] items, int sel, IntConsumer cb) {
        Spinner sp = new Spinner(a); sp.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, items)); sp.setSelection(sel);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() { public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { cb.accept(pos); } public void onNothingSelected(AdapterView<?> p) {} });
        return sp;
    }
    static void ticker(MainActivity a, int ms, Runnable fn) {
        Handler h = new Handler(Looper.getMainLooper()); Runnable tk = new Runnable() { public void run() { fn.run(); h.postDelayed(this, ms); } };
        tk.run(); a.addExit(() -> h.removeCallbacksAndMessages(null));
    }
    static void copy(MainActivity a, String s) { ClipboardManager cm = (ClipboardManager) a.getSystemService(CLIPBOARD_SERVICE); if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("bt", s)); a.toast("Copied"); }
    static double parseD(EditText e, double d) { try { return Double.parseDouble(e.getText().toString().trim()); } catch (Exception x) { return d; } }
    static class SW implements TextWatcher {
        final Consumer<String> cb; SW(Consumer<String> c) { cb = c; }
        public void beforeTextChanged(CharSequence s, int a, int b, int c) {} public void onTextChanged(CharSequence s, int a, int b, int c) {} public void afterTextChanged(Editable e) { cb.accept(e.toString()); }
    }
    static boolean onSensor(MainActivity a, int type, Consumer<float[]> cb) {
        SensorManager m = (SensorManager) a.getSystemService(SENSOR_SERVICE); Sensor s = m.getDefaultSensor(type); if (s == null) return false;
        SensorEventListener l = new SensorEventListener() { public void onSensorChanged(SensorEvent e) { cb.accept(e.values); } public void onAccuracyChanged(Sensor se, int ac) {} };
        m.registerListener(l, s, SensorManager.SENSOR_DELAY_UI); a.addExit(() -> m.unregisterListener(l)); return true;
    }
    static void playPcm(int usage, boolean[] run, PcmGen gen) {
        new Thread(() -> {
            AudioTrack at = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(usage).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(44100).setEncoding(2).setChannelMask(4).build()).setBufferSizeInBytes(4096).build();
            at.play(); short[] buf = new short[1024]; while (run[0]) { gen.fill(buf, 44100); at.write(buf, 0, buf.length); }
            try { at.stop(); at.release(); } catch (Exception ignored) {}
        }).start();
    }
    static void crud(MainActivity a, LinearLayout body, String pref, String[] hints, boolean search, BiConsumer<String[], LinearLayout> onRow, Runnable onChange) {
        LinearLayout add = crd(a); EditText[] ins = new EditText[hints.length];
        for (int i = 0; i < hints.length; i++) { ins[i] = et(a, hints[i]); add.addView(ins[i]); }
        Button sv = bt(a, "+ Save", ACC, BG); add.addView(sv); body.addView(add);
        EditText q = search ? et(a, "Search…") : null; if (q != null) body.addView(q);
        LinearLayout list = col(a, 6); body.addView(list); Runnable[] ren = new Runnable[1];
        ren[0] = () -> {
            list.removeAllViews(); String raw = a.sp(pref).getString("all", "");
            if (raw.isEmpty()) { list.addView(tv(a, "Empty.", 13, MUT, false)); if (onChange != null) onChange.run(); return; }
            String f = q == null ? "" : q.getText().toString().trim().toLowerCase(Locale.US); String[] rows = raw.split("\n");
            for (int i = 0; i < rows.length; i++) {
                final int idx = i; if (!f.isEmpty() && !rows[i].toLowerCase(Locale.US).contains(f)) continue;
                LinearLayout c = crd(a); onRow.accept(rows[i].split("\\|", -1), c);
                Button del = bt(a, "Delete", CARD2, ERR); del.setOnClickListener(v -> { StringBuilder sb = new StringBuilder(); for (int j = 0; j < rows.length; j++) if (j != idx) sb.append(rows[j]).append("\n"); a.sp(pref).edit().putString("all", sb.toString().trim()).apply(); ren[0].run(); });
                c.addView(del); list.addView(c);
            }
            if (onChange != null) onChange.run();
        };
        sv.setOnClickListener(v -> {
            StringBuilder sb = new StringBuilder(); boolean any = false;
            for (int i = 0; i < ins.length; i++) { String s = ins[i].getText().toString().trim().replace("|", " ").replace("\n", " "); if (!s.isEmpty()) any = true; if (i > 0) sb.append("|"); sb.append(s); }
            if (!any) return;
            String cur = a.sp(pref).getString("all", ""); a.sp(pref).edit().putString("all", (cur.isEmpty() ? "" : cur + "\n") + sb).apply();
            for (EditText e : ins) e.setText(""); ren[0].run();
        });
        if (q != null) q.addTextChangedListener(new SW(s -> ren[0].run())); ren[0].run();
    }
    static Uri saveMedia(MainActivity a, String name, String mime, String rel, Uri col, byte[] bytes) throws Exception {
        ContentValues v = new ContentValues(); v.put(MediaStore.MediaColumns.DISPLAY_NAME, name); v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        if (Build.VERSION.SDK_INT >= 29) v.put(MediaStore.MediaColumns.RELATIVE_PATH, rel);
        Uri u = a.getContentResolver().insert(col, v); try (OutputStream os = a.getContentResolver().openOutputStream(u)) { os.write(bytes); } return u;
    }
    static Bitmap loadBmp(MainActivity a, Uri u, int max) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
            try (InputStream is = a.getContentResolver().openInputStream(u)) { BitmapFactory.decodeStream(is, null, o); }
            int s = 1; while (Math.max(o.outWidth / s, o.outHeight / s) > max) s *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options(); o2.inSampleSize = s;
            try (InputStream is = a.getContentResolver().openInputStream(u)) { return BitmapFactory.decodeStream(is, null, o2); }
        } catch (Exception e) { return null; }
    }
    static Bitmap toDocBw(Bitmap src) {
        Bitmap out = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        ColorMatrix cm = new ColorMatrix(); cm.setSaturation(0); cm.postConcat(new ColorMatrix(new float[]{2,0,0,0,-140, 0,2,0,0,-140, 0,0,2,0,-140, 0,0,0,1,0}));
        Paint p = new Paint(); p.setColorFilter(new ColorMatrixColorFilter(cm)); new Canvas(out).drawBitmap(src, 0, 0, p); return out;
    }
    static View camView(MainActivity a, int mode) {
        if (a.needPerm("android.permission.CAMERA", 31)) return null;
        LinearLayout w = col(a, 6); w.setPadding(a.dp(6), a.dp(6), a.dp(6), a.dp(6));
        TextureView tv = new TextureView(a); w.addView(tv, new LinearLayout.LayoutParams(-1, 0, 1f));
        TextView st = mo(a, mode == 4 ? "Cover rear lens + LED gently…" : mode == 5 ? "Aim at Code 39 barcode…" : mode == 1 ? "Doc Scan (B&W)" : "Ready", mode == 4 ? 16 : 12, mode == 4 ? ERR : MUT);
        st.setGravity(Gravity.CENTER); w.addView(st);
        CameraManager cm = (CameraManager) a.getSystemService(CAMERA_SERVICE);
        int[] face = {mode == 3 ? 0 : 1}; boolean[] torch = {mode == 4}, recVid = {false};
        CameraDevice[] dev = {null}; CameraCaptureSession[] sess = {null}; CaptureRequest.Builder[] req = {null};
        ImageReader[] ir = {null}; Rect[] act = {null}; MediaRecorder[] mr = {null}; File[] vTmp = {null};
        Handler h = new Handler(Looper.getMainLooper()); String[] lastCode = {""};
        double[] ppg = new double[180]; long[] ppgT = new long[180]; int[] ppgN = {0};
        Runnable close = () -> {
            if (recVid[0] && mr[0] != null) try { mr[0].stop(); mr[0].release(); } catch (Exception ignored) {}
            recVid[0] = false; mr[0] = null;
            try { if (sess[0] != null) sess[0].close(); } catch (Exception ignored) {} sess[0] = null;
            try { if (dev[0] != null) dev[0].close(); } catch (Exception ignored) {} dev[0] = null;
            try { if (ir[0] != null) ir[0].close(); } catch (Exception ignored) {} ir[0] = null;
        };
        if (mode <= 2) w.addView(sld(a, 30, 0, p -> {
            if (act[0] == null || req[0] == null || sess[0] == null) return;
            float f = 1f + p / 10f; int W = act[0].width(), H = act[0].height(), nw = (int) (W / f), nh = (int) (H / f);
            req[0].set(CaptureRequest.SCALER_CROP_REGION, new Rect((W - nw) / 2, (H - nh) / 2, (W + nw) / 2, (H + nh) / 2));
            try { sess[0].setRepeatingRequest(req[0].build(), null, h); } catch (Exception ignored) {}
        }));
        Runnable[] openRef = new Runnable[1];
        openRef[0] = () -> {
            close.run(); if (!tv.isAvailable()) return; String cid = null;
            try { for (String id : cm.getCameraIdList()) if (Objects.equals(cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING), face[0])) { cid = id; break; } } catch (Exception ignored) {}
            if (cid == null) { st.setText("No camera"); return; }
            try {
                act[0] = cm.getCameraCharacteristics(cid).get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
                if (mode <= 1) {
                    ir[0] = ImageReader.newInstance(1280, 960, ImageFormat.JPEG, 2);
                    ir[0].setOnImageAvailableListener(r -> {
                        Image img = r.acquireLatestImage(); if (img == null) return;
                        try {
                            ByteBuffer bb = img.getPlanes()[0].getBuffer(); byte[] b = new byte[bb.remaining()]; bb.get(b);
                            String fn = (mode == 1 ? "SCAN_" : "IMG_") + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + (mode == 1 ? ".png" : ".jpg");
                            if (mode == 1) {
                                Bitmap bmp = BitmapFactory.decodeByteArray(b, 0, b.length), bw = toDocBw(bmp); ByteArrayOutputStream bos = new ByteArrayOutputStream();
                                bw.compress(Bitmap.CompressFormat.PNG, 95, bos); saveMedia(a, fn, "image/png", Environment.DIRECTORY_PICTURES + "/BirToolbox", MediaStore.Images.Media.EXTERNAL_CONTENT_URI, bos.toByteArray());
                                bmp.recycle(); bw.recycle();
                            } else saveMedia(a, fn, "image/jpeg", Environment.DIRECTORY_DCIM + "/BirToolbox", MediaStore.Images.Media.EXTERNAL_CONTENT_URI, b);
                            h.post(() -> { st.setText("Saved " + fn); a.toast("Saved " + fn); });
                        } catch (Exception e) { h.post(() -> st.setText("Save err")); } finally { img.close(); }
                    }, h);
                } else if (mode == 4 || mode == 5) {
                    ir[0] = ImageReader.newInstance(mode == 4 ? 160 : 640, mode == 4 ? 120 : 480, ImageFormat.YUV_420_888, 2);
                    ir[0].setOnImageAvailableListener(r -> {
                        Image img = r.acquireLatestImage(); if (img == null) return;
                        try {
                            Image.Plane pl = img.getPlanes()[0]; ByteBuffer y = pl.getBuffer(); int iw = img.getWidth(), ih = img.getHeight(), rs = pl.getRowStride();
                            if (mode == 4) {
                                long sum = 0; int cnt = 0; for (int py = ih/3; py < 2*ih/3; py += 2) for (int px = iw/3; px < 2*iw/3; px += 2) { sum += y.get(py*rs+px) & 0xFF; cnt++; }
                                double avg = sum / (double) Math.max(1, cnt); long now = SystemClock.elapsedRealtime();
                                if (ppgN[0] < 180) { ppg[ppgN[0]] = avg; ppgT[ppgN[0]] = now; ppgN[0]++; } else { System.arraycopy(ppg, 1, ppg, 0, 179); System.arraycopy(ppgT, 1, ppgT, 0, 179); ppg[179] = avg; ppgT[179] = now; }
                                String res = avg < 30 ? "Place finger on rear lens + LED" : calcBpm(ppg, ppgT, ppgN[0]); h.post(() -> st.setText(res));
                            } else {
                                byte[] row = new byte[iw]; for (int dy : new int[]{0, -10, 10}) { y.position((ih/2+dy)*rs); y.get(row, 0, iw); String dec = T2.decode1D(row); if (dec != null) { lastCode[0] = dec; h.post(() -> st.setText("✓ " + dec)); break; } }
                            }
                        } catch (Exception ignored) {} finally { img.close(); }
                    }, h);
                }
                cm.openCamera(cid, new CameraDevice.StateCallback() {
                    public void onOpened(CameraDevice d) {
                        dev[0] = d;
                        try {
                            SurfaceTexture s = tv.getSurfaceTexture(); s.setDefaultBufferSize(1280, 960); Surface sf = new Surface(s);
                            List<Surface> outs = new ArrayList<>(); outs.add(sf);
                            req[0] = d.createCaptureRequest(recVid[0] ? 3 : 1); req[0].addTarget(sf);
                            if (torch[0]) req[0].set(CaptureRequest.FLASH_MODE, 2);
                            if (recVid[0] && mr[0] != null) { outs.add(mr[0].getSurface()); req[0].addTarget(mr[0].getSurface()); }
                            else if (ir[0] != null) { outs.add(ir[0].getSurface()); if (mode >= 4) req[0].addTarget(ir[0].getSurface()); }
                            d.createCaptureSession(outs, new CameraCaptureSession.StateCallback() {
                                public void onConfigured(CameraCaptureSession cs) { sess[0] = cs; try { cs.setRepeatingRequest(req[0].build(), null, h); } catch (Exception ignored) {} }
                                public void onConfigureFailed(CameraCaptureSession cs) {}
                            }, h);
                        } catch (Exception ignored) {}
                    }
                    public void onDisconnected(CameraDevice d) { d.close(); } public void onError(CameraDevice d, int e) { d.close(); }
                }, h);
            } catch (Exception e) { st.setText("Cam err"); }
        };
        if (mode <= 1) {
            Button flip = bt(a, "↺ Flip", CARD2, TXT), shot = bt(a, mode == 1 ? "SCAN" : "● PHOTO", ACC, BG), fl = bt(a, "⚡", CARD2, WARN), vid = bt(a, "🎥 Rec", CARD2, ERR);
            flip.setOnClickListener(v -> { face[0] = face[0] == 1 ? 0 : 1; torch[0] = false; openRef[0].run(); });
            fl.setOnClickListener(v -> { if (req[0] != null && sess[0] != null) { torch[0] = !torch[0]; req[0].set(CaptureRequest.FLASH_MODE, torch[0] ? 2 : 0); try { sess[0].setRepeatingRequest(req[0].build(), null, h); } catch (Exception ignored) {} } });
            shot.setOnClickListener(v -> {
                if (dev[0] == null || sess[0] == null || ir[0] == null) return;
                try { CaptureRequest.Builder c = dev[0].createCaptureRequest(2); c.addTarget(ir[0].getSurface()); c.set(CaptureRequest.FLASH_MODE, torch[0] ? 2 : 0); Rect cr = req[0].get(CaptureRequest.SCALER_CROP_REGION); if (cr != null) c.set(CaptureRequest.SCALER_CROP_REGION, cr); sess[0].capture(c.build(), null, h); } catch (Exception ignored) {}
            });
            vid.setOnClickListener(v -> {
                if (!recVid[0]) try {
                    close.run(); vTmp[0] = new File(a.getCacheDir(), "vtmp.mp4"); MediaRecorder m = new MediaRecorder();
                    boolean mic = a.checkSelfPermission("android.permission.RECORD_AUDIO") == 0; if (mic) m.setAudioSource(1);
                    m.setVideoSource(2); m.setOutputFormat(2); m.setVideoEncoder(2); m.setVideoSize(1280, 720); m.setVideoFrameRate(30); m.setVideoEncodingBitRate(4000000);
                    if (mic) { m.setAudioEncoder(3); m.setAudioEncodingBitRate(96000); m.setAudioSamplingRate(44100); }
                    m.setOutputFile(vTmp[0].getAbsolutePath()); m.prepare(); m.start(); mr[0] = m; recVid[0] = true; vid.setText("■ Stop"); st.setText("Recording MP4…"); openRef[0].run();
                } catch (Exception e) { recVid[0] = false; st.setText("Vid err"); openRef[0].run(); }
                else {
                    try { mr[0].stop(); mr[0].release(); } catch (Exception ignored) {} mr[0] = null; recVid[0] = false; vid.setText("🎥 Rec");
                    try { byte[] b = java.nio.file.Files.readAllBytes(vTmp[0].toPath()); String fn = "VID_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".mp4"; saveMedia(a, fn, "video/mp4", Environment.DIRECTORY_MOVIES + "/BirToolbox", MediaStore.Video.Media.EXTERNAL_CONTENT_URI, b); vTmp[0].delete(); st.setText("Saved " + fn); a.toast("Saved " + fn); } catch (Exception e) { st.setText("Save err"); }
                    openRef[0].run();
                }
            });
            w.addView(mode == 0 ? rowWt(a, new View[]{flip, shot, vid, fl}, 1, 1.3f, 1, 0.6f) : rowWt(a, new View[]{flip, shot, fl}, 1, 1.3f, 0.6f));
        } else if (mode == 5) {
            Button cp = bt(a, "Copy Decoded Code", ACC, BG); cp.setOnClickListener(v -> { if (!lastCode[0].isEmpty()) copy(a, lastCode[0]); }); w.addView(cp);
        }
        tv.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(SurfaceTexture s, int W, int H) { openRef[0].run(); }
            public void onSurfaceTextureSizeChanged(SurfaceTexture s, int W, int H) {} public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { close.run(); return true; } public void onSurfaceTextureUpdated(SurfaceTexture s) {}
        });
        a.addExit(close); return w;
    }
    private static String calcBpm(double[] v, long[] t, int n) {
        if (n < 40) return "Measuring pulse…"; long lp = 0; List<Double> bs = new ArrayList<>();
        for (int i = 10; i < n - 3; i++) {
            double ma = 0; for (int k = i - 10; k <= i + 3; k++) ma += v[k]; ma /= 14.0;
            if (v[i] - ma > v[i - 1] - ma && v[i] - ma >= v[i + 1] - ma && v[i] - ma > 0.12) { if (lp > 0) { long dt = t[i] - lp; if (dt > 320 && dt < 1500) bs.add(60000.0 / dt); } lp = t[i]; }
        }
        if (bs.isEmpty()) return "Hold steady on lens+LED…"; double s = 0; for (double b : bs) s += b; return String.format(Locale.US, "♥ %.0f BPM (%d beats)", s / bs.size(), bs.size());
    }
    public static class AlarmRx extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) {
            String msg = i.getStringExtra("msg"); if (msg == null) msg = "Alarm!";
            try { NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE); nm.createNotificationChannel(new NotificationChannel("bt_alarm", "Alarms", 4)); nm.notify(101, new Notification.Builder(c, "bt_alarm").setContentTitle("BirToolbox Alarm").setContentText(msg).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setAutoCancel(true).build()); } catch (Exception ignored) {}
            try { Ringtone r = RingtoneManager.getRingtone(c, RingtoneManager.getDefaultUri(4)); if (r != null) r.play(); Vibrator v = (Vibrator) c.getSystemService(VIBRATOR_SERVICE); if (v != null) v.vibrate(VibrationEffect.createOneShot(1200, -1)); } catch (Exception ignored) {}
        }
    }
    public static class RecSvc extends Service {
        @Override public int onStartCommand(Intent i, int f, int id) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE); nm.createNotificationChannel(new NotificationChannel("bt_rec", "Screen Rec", 2));
            Notification n = new Notification.Builder(this, "bt_rec").setContentTitle("BirToolbox Screen Rec").setContentText("Recording screen…").setSmallIcon(android.R.drawable.ic_media_play).build();
            if (Build.VERSION.SDK_INT >= 29) startForeground(202, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION); else startForeground(202, n);
            if (recReady != null) { Runnable r = recReady; recReady = null; r.run(); } return START_NOT_STICKY;
        }
        @Override public IBinder onBind(Intent i) { return null; }
    }
}
