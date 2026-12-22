package com.birtoolbox;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

class ToolsMediaDevice {
    // 1. Voice Recorder (AAC/M4A + playback list)
    static View recorder(MainActivity a, LinearLayout body) {
        if (a.needPerm("android.permission.RECORD_AUDIO", 40)) return null;
        File dir = new File(a.getFilesDir(), "recordings");
        if (!dir.exists()) dir.mkdirs();

        LinearLayout c = MainActivity.card(a);
        Button recBtn = MainActivity.btn(a, "● Record", MainActivity.DANGER, MainActivity.TEXT);
        TextView status = MainActivity.mono(a, "Ready", 14, MainActivity.MUTED);
        LinearLayout list = MainActivity.col(a, 6);
        c.addView(recBtn); c.addView(status); c.addView(list);
        body.addView(c);

        final MediaRecorder[] mr = {null};
        final MediaPlayer[] mp = {null};
        final Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            list.removeAllViews();
            File[] files = dir.listFiles();
            if (files == null || files.length == 0) {
                list.addView(MainActivity.tv(a, "No recordings yet.", 13, MainActivity.MUTED, false));
                return;
            }
            Arrays.sort(files, (x, y) -> Long.compare(y.lastModified(), x.lastModified()));
            for (File f : files) {
                LinearLayout row = MainActivity.row(a, 6);
                row.addView(MainActivity.mono(a, f.getName() + " (" + (f.length() / 1024) + " KB)", 12, MainActivity.TEXT), MainActivity.weight(1));
                Button play = MainActivity.btn(a, "▶", MainActivity.ACCENT, MainActivity.BG);
                Button del = MainActivity.btn(a, "×", MainActivity.CARD2, MainActivity.DANGER);
                play.setOnClickListener(v -> {
                    try {
                        if (mp[0] != null) mp[0].release();
                        mp[0] = new MediaPlayer();
                        mp[0].setDataSource(f.getAbsolutePath());
                        mp[0].prepare(); mp[0].start();
                        status.setText("Playing " + f.getName());
                    } catch (Exception e) { status.setText("Play error"); }
                });
                del.setOnClickListener(v -> { f.delete(); refresh[0].run(); });
                row.addView(play, MainActivity.lp(a.dp(40), a.dp(36)));
                row.addView(del, MainActivity.lp(a.dp(40), a.dp(36)));
                list.addView(row);
            }
        };

        recBtn.setOnClickListener(v -> {
            if (mr[0] == null) {
                try {
                    String fn = "rec_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".m4a";
                    File out = new File(dir, fn);
                    MediaRecorder r = new MediaRecorder();
                    r.setAudioSource(MediaRecorder.AudioSource.MIC);
                    r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                    r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                    r.setAudioEncodingBitRate(96000);
                    r.setAudioSamplingRate(44100);
                    r.setOutputFile(out.getAbsolutePath());
                    r.prepare(); r.start();
                    mr[0] = r;
                    recBtn.setText("■ Stop");
                    status.setText("Recording " + fn);
                } catch (Exception e) { status.setText("Rec error: " + e.getMessage()); }
            } else {
                try { mr[0].stop(); mr[0].release(); } catch (Exception ignored) {}
                mr[0] = null;
                recBtn.setText("● Record");
                status.setText("Saved");
                refresh[0].run();
            }
        });
        refresh[0].run();
        a.setExitHook(() -> {
            try { if (mr[0] != null) { mr[0].stop(); mr[0].release(); } } catch (Exception ignored) {}
            try { if (mp[0] != null) mp[0].release(); } catch (Exception ignored) {}
        });
        return null;
    }

    // 2. Tone Generator & Metronome
    static View toneMetronome(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        c.addView(MainActivity.tv(a, "Sine Tone Generator", 16, MainActivity.ACCENT, true));
        TextView hzTv = MainActivity.mono(a, "440 Hz (A4)", 20, MainActivity.TEXT);
        SeekBar hzBar = new SeekBar(a); hzBar.setMax(2000); hzBar.setProgress(440);
        Button tBtn = MainActivity.btn(a, "Play Tone", MainActivity.ACCENT, MainActivity.BG);
        final boolean[] playing = {false};
        final int[] freq = {440};
        hzBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                freq[0] = Math.max(40, p);
                hzTv.setText(freq[0] + " Hz");
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        tBtn.setOnClickListener(v -> {
            playing[0] = !playing[0];
            tBtn.setText(playing[0] ? "Stop Tone" : "Play Tone");
            if (playing[0]) {
                new Thread(() -> {
                    int sr = 44100;
                    AudioTrack at = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                        .setAudioFormat(new AudioFormat.Builder().setSampleRate(sr).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setBufferSizeInBytes(4096).build();
                    at.play();
                    short[] buf = new short[1024];
                    double ph = 0;
                    while (playing[0]) {
                        double inc = 2 * Math.PI * freq[0] / sr;
                        for (int i = 0; i < buf.length; i++) { buf[i] = (short) (Math.sin(ph) * 20000); ph += inc; }
                        at.write(buf, 0, buf.length);
                    }
                    try { at.stop(); at.release(); } catch (Exception ignored) {}
                }).start();
            }
        });
        c.addView(hzTv); c.addView(hzBar); c.addView(tBtn);
        body.addView(c);

        // Metronome
        LinearLayout m = MainActivity.card(a);
        m.addView(MainActivity.tv(a, "Metronome", 16, MainActivity.ACCENT, true));
        final int[] bpm = {120};
        final boolean[] mRun = {false};
        TextView bpmTv = MainActivity.mono(a, "120 BPM", 20, MainActivity.TEXT);
        SeekBar bpmBar = new SeekBar(a); bpmBar.setMax(220); bpmBar.setProgress(120);
        Button mBtn = MainActivity.btn(a, "Start Metronome", MainActivity.ACCENT2, MainActivity.BG);
        bpmBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { bpm[0] = Math.max(30, p); bpmTv.setText(bpm[0] + " BPM"); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        mBtn.setOnClickListener(v -> {
            mRun[0] = !mRun[0];
            mBtn.setText(mRun[0] ? "Stop Metronome" : "Start Metronome");
            if (mRun[0]) {
                new Thread(() -> {
                    int sr = 44100;
                    short[] click = new short[1500];
                    for (int i = 0; i < click.length; i++) click[i] = (short) (Math.sin(i * 0.18) * 24000 * (1 - i / 1500.0));
                    AudioTrack at = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                        .setAudioFormat(new AudioFormat.Builder().setSampleRate(sr).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setBufferSizeInBytes(4096).build();
                    at.play();
                    while (mRun[0]) {
                        at.write(click, 0, click.length);
                        try { Thread.sleep(Math.max(100, 60000 / bpm[0])); } catch (InterruptedException ignored) {}
                    }
                    try { at.stop(); at.release(); } catch (Exception ignored) {}
                }).start();
            }
        });
        m.addView(bpmTv); m.addView(bpmBar); m.addView(mBtn);
        body.addView(m);
        a.setExitHook(() -> { playing[0] = false; mRun[0] = false; });
        return null;
    }

    // 3. Offline File Manager + ZIP compress/extract
    static View fileManager(MainActivity a, LinearLayout body) {
        final File[] cur = {a.getExternalFilesDir(null) != null ? a.getExternalFilesDir(null) : a.getFilesDir()};
        LinearLayout c = MainActivity.card(a);
        TextView pathTv = MainActivity.mono(a, "", 12, MainActivity.ACCENT);
        LinearLayout bar = MainActivity.row(a, 6);
        Button up = MainActivity.btn(a, "↑ Up", MainActivity.CARD2, MainActivity.TEXT);
        Button home = MainActivity.btn(a, "App", MainActivity.CARD2, MainActivity.TEXT);
        Button dl = MainActivity.btn(a, "Downloads", MainActivity.CARD2, MainActivity.TEXT);
        Button mkdir = MainActivity.btn(a, "+ Dir", MainActivity.CARD2, MainActivity.ACCENT);
        bar.addView(up, MainActivity.weight(1));
        bar.addView(home, MainActivity.weight(1));
        bar.addView(dl, MainActivity.weight(1.2f));
        bar.addView(mkdir, MainActivity.weight(1));
        LinearLayout list = MainActivity.col(a, 4);
        c.addView(pathTv); c.addView(bar); c.addView(list);
        body.addView(c);

        final Runnable[] render = new Runnable[1];
        render[0] = () -> {
            pathTv.setText(cur[0].getAbsolutePath());
            list.removeAllViews();
            File[] items = cur[0].listFiles();
            if (items == null) { list.addView(MainActivity.tv(a, "Access denied / empty", 13, MainActivity.MUTED, false)); return; }
            Arrays.sort(items, (x, y) -> (x.isDirectory() == y.isDirectory()) ? x.getName().compareToIgnoreCase(y.getName()) : (x.isDirectory() ? -1 : 1));
            for (File f : items) {
                LinearLayout row = MainActivity.row(a, 4);
                String tag = f.isDirectory() ? "📁 " : "📄 ";
                String sz = f.isDirectory() ? "" : " (" + (f.length() / 1024) + " KB)";
                TextView tv = MainActivity.mono(a, tag + f.getName() + sz, 12, MainActivity.TEXT);
                tv.setOnClickListener(v -> {
                    if (f.isDirectory()) { cur[0] = f; render[0].run(); return; }
                    String nm = f.getName().toLowerCase(Locale.US);
                    if (nm.endsWith(".jpg") || nm.endsWith(".jpeg") || nm.endsWith(".png") || nm.endsWith(".webp")) {
                        ToolsApps.showImageViewer(a, android.net.Uri.fromFile(f), f.getName());
                    } else if (nm.endsWith(".txt") || nm.endsWith(".md") || nm.endsWith(".json") || nm.endsWith(".xml") || nm.endsWith(".csv") || nm.endsWith(".log")) {
                        openTextFile(a, f);
                    } else a.toast(f.length() + " bytes");
                });
                row.addView(tv, MainActivity.weight(1));
                if (!f.isDirectory()) {
                    Button zb = MainActivity.btn(a, f.getName().endsWith(".zip") ? "Unz" : "Zip", MainActivity.CARD2, MainActivity.ACCENT);
                    zb.setOnClickListener(v -> {
                        try {
                            if (f.getName().endsWith(".zip")) unzip(f, cur[0]);
                            else zipFile(f, new File(cur[0], f.getName() + ".zip"));
                            render[0].run();
                            a.toast("Done");
                        } catch (Exception e) { a.toast("Error: " + e.getMessage()); }
                    });
                    row.addView(zb, MainActivity.lp(-2, a.dp(32)));
                }
                Button del = MainActivity.btn(a, "×", MainActivity.CARD2, MainActivity.DANGER);
                del.setOnClickListener(v -> { f.delete(); render[0].run(); });
                row.addView(del, MainActivity.lp(a.dp(32), a.dp(32)));
                list.addView(row);
            }
        };
        mkdir.setOnClickListener(v -> {
            android.widget.EditText nm = MainActivity.input(a, "Folder name");
            new android.app.AlertDialog.Builder(a).setTitle("New Folder").setView(nm)
                .setPositiveButton("Create", (d, w) -> { new File(cur[0], nm.getText().toString().trim()).mkdirs(); render[0].run(); })
                .setNegativeButton("Cancel", null).show();
        });
        up.setOnClickListener(v -> { if (cur[0].getParentFile() != null) { cur[0] = cur[0].getParentFile(); render[0].run(); } });
        home.setOnClickListener(v -> { cur[0] = a.getFilesDir(); render[0].run(); });
        dl.setOnClickListener(v -> { cur[0] = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS); render[0].run(); });
        render[0].run();
        return null;
    }

    private static void openTextFile(MainActivity a, File f) {
        a.openCustom("📄 " + f.getName(), (act, body) -> {
            LinearLayout c = MainActivity.card(act);
            android.widget.EditText et = MainActivity.input(act, "");
            et.setMinLines(16);
            et.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
            try (FileInputStream fis = new FileInputStream(f)) {
                byte[] data = new byte[(int) Math.min(f.length(), 200_000)];
                int n = fis.read(data);
                if (n > 0) et.setText(new String(data, 0, n, java.nio.charset.StandardCharsets.UTF_8));
            } catch (Exception e) { act.toast("Read err"); }
            Button save = MainActivity.btn(act, "Save File", MainActivity.ACCENT, MainActivity.BG);
            save.setOnClickListener(v -> {
                try (FileOutputStream fos = new FileOutputStream(f)) {
                    fos.write(et.getText().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    act.toast("Saved");
                } catch (Exception e) { act.toast("Write err"); }
            });
            c.addView(save); c.addView(et);
            body.addView(c);
            return null;
        });
    }

    private static void zipFile(File src, File dst) throws Exception {
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(dst));
             FileInputStream fis = new FileInputStream(src)) {
            zos.putNextEntry(new ZipEntry(src.getName()));
            byte[] buf = new byte[4096]; int n;
            while ((n = fis.read(buf)) > 0) zos.write(buf, 0, n);
            zos.closeEntry();
        }
    }

    private static void unzip(File zip, File outDir) throws Exception {
        String base = outDir.getCanonicalPath() + File.separator;
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zip))) {
            ZipEntry e; byte[] buf = new byte[4096];
            while ((e = zis.getNextEntry()) != null) {
                File f = new File(outDir, e.getName());
                if (!f.getCanonicalPath().startsWith(base)) throw new SecurityException("Zip slip blocked");
                if (e.isDirectory()) f.mkdirs();
                else {
                    if (f.getParentFile() != null) f.getParentFile().mkdirs();
                    try (FileOutputStream fos = new FileOutputStream(f)) {
                        int n; while ((n = zis.read(buf)) > 0) fos.write(buf, 0, n);
                    }
                }
            }
        }
    }

    // 4. Device & Battery Info
    static View deviceInfo(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        ActivityManager am = (ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        Intent bat = a.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int lvl = bat != null ? bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) : -1;
        int temp = bat != null ? bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) : 0;
        int volt = bat != null ? bat.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) : 0;
        SensorManager sm = (SensorManager) a.getSystemService(Context.SENSOR_SERVICE);

        StringBuilder sb = new StringBuilder();
        sb.append("Device:   ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append("\n");
        sb.append("Android:  ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("ABI:      ").append(Arrays.toString(Build.SUPPORTED_ABIS)).append("\n");
        sb.append("CPU:      ").append(Runtime.getRuntime().availableProcessors()).append(" cores\n");
        sb.append(String.format(Locale.US, "RAM:      %.2f / %.2f GB free\n", mi.availMem / 1e9, mi.totalMem / 1e9));
        sb.append(String.format(Locale.US, "Storage:  %.1f / %.1f GB free\n", sf.getAvailableBytes() / 1e9, sf.getTotalBytes() / 1e9));
        sb.append(String.format(Locale.US, "Display:  %dx%d (%.0f dpi)\n", dm.widthPixels, dm.heightPixels, dm.xdpi));
        sb.append(String.format(Locale.US, "Battery:  %d%%  %.1f°C  %d mV\n", lvl, temp / 10f, volt));
        sb.append("Sensors:  ").append(sm.getSensorList(Sensor.TYPE_ALL).size()).append("\n\n");
        for (Sensor s : sm.getSensorList(Sensor.TYPE_ALL)) sb.append("• ").append(s.getName()).append("\n");

        TextView tv = MainActivity.mono(a, sb.toString(), 12, MainActivity.TEXT);
        tv.setTextIsSelectable(true);
        c.addView(tv);
        body.addView(c);
        return null;
    }
}
