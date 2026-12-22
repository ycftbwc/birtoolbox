package com.birtoolbox;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

class ToolsSensors {
    private static SensorManager sm(MainActivity a) {
        return (SensorManager) a.getSystemService(Context.SENSOR_SERVICE);
    }

    // 1. Compass
    static View compass(MainActivity a, LinearLayout body) {
        SensorManager m = sm(a);
        Sensor acc = m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        Sensor mag = m.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        final float[] g = new float[3], mf = new float[3], deg = {0};
        final boolean[] has = {false, false};

        LinearLayout c = MainActivity.card(a);
        TextView readout = MainActivity.mono(a, "—°", 34, MainActivity.ACCENT);
        readout.setGravity(Gravity.CENTER);
        c.addView(readout);

        View dial = new View(a) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override
            protected void onDraw(Canvas cv) {
                float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy) - 24;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4); p.setColor(MainActivity.MUTED);
                cv.drawCircle(cx, cy, r, p);
                cv.save();
                cv.rotate(-deg[0], cx, cy);
                p.setStyle(Paint.Style.FILL);
                p.setColor(MainActivity.DANGER);
                cv.drawLine(cx, cy - r + 14, cx, cy, p);
                p.setStrokeWidth(8);
                cv.drawLine(cx, cy - r + 18, cx, cy, p);
                p.setColor(MainActivity.TEXT);
                cv.drawLine(cx, cy, cx, cy + r - 18, p);
                p.setTextSize(34); p.setTextAlign(Paint.Align.CENTER);
                cv.drawText("N", cx, cy - r - 2 + 44, p);
                p.setColor(MainActivity.MUTED);
                cv.drawText("S", cx, cy + r - 14, p);
                cv.drawText("E", cx + r - 24, cy + 12, p);
                cv.drawText("W", cx - r + 24, cy + 12, p);
                cv.restore();
            }
        };
        dial.setMinimumHeight(a.dp(270));
        c.addView(dial, MainActivity.lp(-1, a.dp(270)));
        if (acc == null || mag == null) c.addView(MainActivity.tv(a, "Compass sensor unavailable", 13, MainActivity.WARN, false));
        body.addView(c);

        SensorEventListener l = new SensorEventListener() {
            public void onSensorChanged(SensorEvent e) {
                if (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER) { System.arraycopy(e.values, 0, g, 0, 3); has[0] = true; }
                if (e.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) { System.arraycopy(e.values, 0, mf, 0, 3); has[1] = true; }
                if (!has[0] || !has[1]) return;
                float[] R = new float[9], I = new float[9], ori = new float[3];
                if (SensorManager.getRotationMatrix(R, I, g, mf)) {
                    SensorManager.getOrientation(R, ori);
                    float d = (float) ((Math.toDegrees(ori[0]) + 360) % 360);
                    deg[0] = d;
                    String[] dirs = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
                    readout.setText(String.format(Locale.US, "%.0f° %s", d, dirs[Math.round(d / 45f) % 8]));
                    dial.invalidate();
                }
            }
            public void onAccuracyChanged(Sensor s, int acc) {}
        };
        if (acc != null) m.registerListener(l, acc, SensorManager.SENSOR_DELAY_UI);
        if (mag != null) m.registerListener(l, mag, SensorManager.SENSOR_DELAY_UI);
        a.setExitHook(() -> m.unregisterListener(l));
        return null;
    }

    // 2. Bubble Level & Protractor
    static View level(MainActivity a, LinearLayout body) {
        SensorManager m = sm(a);
        Sensor acc = m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        final float[] tilt = {0, 0};

        LinearLayout c = MainActivity.card(a);
        TextView out = MainActivity.mono(a, "X: 0.0°  Y: 0.0°", 22, MainActivity.ACCENT);
        out.setGravity(Gravity.CENTER);
        c.addView(out);

        View bubble = new View(a) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override
            protected void onDraw(Canvas cv) {
                float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy) - 20;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4); p.setColor(MainActivity.MUTED);
                cv.drawCircle(cx, cy, r, p);
                cv.drawCircle(cx, cy, 34, p);
                cv.drawLine(cx - r, cy, cx + r, cy, p);
                cv.drawLine(cx, cy - r, cx, cy + r, p);
                float bx = cx + (tilt[0] / 90f) * (r - 24);
                float by = cy + (tilt[1] / 90f) * (r - 24);
                boolean flat = Math.abs(tilt[0]) < 1.5f && Math.abs(tilt[1]) < 1.5f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(flat ? MainActivity.ACCENT2 : MainActivity.ACCENT);
                cv.drawCircle(bx, by, 26, p);
            }
        };
        c.addView(bubble, MainActivity.lp(-1, a.dp(270)));
        body.addView(c);

        SensorEventListener l = new SensorEventListener() {
            public void onSensorChanged(SensorEvent e) {
                float x = e.values[0], y = e.values[1], z = e.values[2];
                float norm = (float) Math.max(0.01, Math.sqrt(x * x + y * y + z * z));
                tilt[0] = (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, -x / norm))));
                tilt[1] = (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, y / norm))));
                out.setText(String.format(Locale.US, "X: %.1f°  Y: %.1f°", tilt[0], tilt[1]));
                bubble.invalidate();
            }
            public void onAccuracyChanged(Sensor s, int acc) {}
        };
        if (acc != null) m.registerListener(l, acc, SensorManager.SENSOR_DELAY_UI);
        a.setExitHook(() -> m.unregisterListener(l));
        return null;
    }

    // 3. Calibrated Screen Ruler (mm/cm on left, inch on right)
    static View ruler(MainActivity a, LinearLayout body) {
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        final float ppmm = dm.ydpi / 25.4f;
        final float ppi = dm.ydpi;
        return new View(a) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override
            protected void onDraw(Canvas cv) {
                cv.drawColor(MainActivity.BG);
                p.setColor(MainActivity.TEXT);
                p.setStrokeWidth(2);
                p.setTextSize(30);
                int maxMm = (int) (getHeight() / ppmm);
                for (int mm = 0; mm <= maxMm; mm++) {
                    float y = mm * ppmm + 20;
                    float len = mm % 10 == 0 ? 78 : mm % 5 == 0 ? 52 : 28;
                    cv.drawLine(0, y, len, y, p);
                    if (mm % 10 == 0) cv.drawText((mm / 10) + " cm", len + 10, y + 10, p);
                }
                int max16 = (int) ((getHeight() / ppi) * 16);
                float w = getWidth();
                for (int i = 0; i <= max16; i++) {
                    float y = (i / 16f) * ppi + 20;
                    float len = i % 16 == 0 ? 78 : i % 8 == 0 ? 54 : i % 4 == 0 ? 38 : 22;
                    cv.drawLine(w, y, w - len, y, p);
                    if (i % 16 == 0) {
                        p.setTextAlign(Paint.Align.RIGHT);
                        cv.drawText((i / 16) + " in", w - len - 10, y + 10, p);
                        p.setTextAlign(Paint.Align.LEFT);
                    }
                }
            }
        };
    }

    // 4. Sound / Decibel Meter (Microphone RMS)
    static View soundMeter(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        TextView dbTv = MainActivity.mono(a, "— dB", 42, MainActivity.ACCENT);
        dbTv.setGravity(Gravity.CENTER);
        TextView mm = MainActivity.mono(a, "Min: —  Max: —", 14, MainActivity.MUTED);
        mm.setGravity(Gravity.CENTER);
        c.addView(dbTv); c.addView(mm);
        body.addView(c);

        if (a.needPerm("android.permission.RECORD_AUDIO", 20)) return null;
        final boolean[] run = {true};
        final double[] minDb = {999}, maxDb = {0};
        Handler h = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            int sr = 16000;
            int minBuf = Math.max(2048, AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT));
            AudioRecord rec;
            try {
                rec = new AudioRecord(MediaRecorder.AudioSource.MIC, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf);
                rec.startRecording();
            } catch (Exception e) {
                h.post(() -> dbTv.setText("Mic error"));
                return;
            }
            short[] buf = new short[1024];
            while (run[0]) {
                int n = rec.read(buf, 0, buf.length);
                if (n > 0) {
                    double sum = 0;
                    for (int i = 0; i < n; i++) sum += buf[i] * (double) buf[i];
                    double rms = Math.sqrt(sum / n);
                    double db = rms > 1 ? 20 * Math.log10(rms) : 0;
                    if (db < minDb[0]) minDb[0] = db;
                    if (db > maxDb[0]) maxDb[0] = db;
                    h.post(() -> {
                        dbTv.setText(String.format(Locale.US, "%.1f dB", db));
                        mm.setText(String.format(Locale.US, "Min: %.1f  Max: %.1f (approx)", minDb[0], maxDb[0]));
                    });
                }
            }
            try { rec.stop(); rec.release(); } catch (Exception ignored) {}
        }).start();
        a.setExitHook(() -> run[0] = false);
        return null;
    }

    // 5. Light Meter (Lux)
    static View lightMeter(MainActivity a, LinearLayout body) {
        return simpleSensor(a, body, Sensor.TYPE_LIGHT, "lux", "Ambient Light");
    }

    // 6. Metal Detector (Magnetometer µT)
    static View metalDetector(MainActivity a, LinearLayout body) {
        SensorManager m = sm(a);
        Sensor s = m.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        LinearLayout c = MainActivity.card(a);
        TextView big = MainActivity.mono(a, "— µT", 38, MainActivity.ACCENT);
        big.setGravity(Gravity.CENTER);
        TextView hint = MainActivity.tv(a, "Normal Earth field ≈ 25–65 µT", 13, MainActivity.MUTED, false);
        hint.setGravity(Gravity.CENTER);
        c.addView(big); c.addView(hint);
        if (s == null) c.addView(MainActivity.tv(a, "Magnetometer unavailable", 13, MainActivity.WARN, false));
        body.addView(c);
        SensorEventListener l = new SensorEventListener() {
            public void onSensorChanged(SensorEvent e) {
                double mag = Math.sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]);
                big.setText(String.format(Locale.US, "%.1f µT", mag));
                big.setTextColor(mag > 100 ? MainActivity.DANGER : mag > 70 ? MainActivity.WARN : MainActivity.ACCENT);
            }
            public void onAccuracyChanged(Sensor se, int ac) {}
        };
        if (s != null) m.registerListener(l, s, SensorManager.SENSOR_DELAY_UI);
        a.setExitHook(() -> m.unregisterListener(l));
        return null;
    }

    // 7. Step Counter
    static View stepCounter(MainActivity a, LinearLayout body) {
        if (Build.VERSION.SDK_INT >= 29 && a.needPerm("android.permission.ACTIVITY_RECOGNITION", 21)) return null;
        return simpleSensor(a, body, Sensor.TYPE_STEP_COUNTER, "steps", "Since last boot");
    }

    // 8. Barometer / Altimeter
    static View altimeter(MainActivity a, LinearLayout body) {
        SensorManager m = sm(a);
        Sensor s = m.getDefaultSensor(Sensor.TYPE_PRESSURE);
        LinearLayout c = MainActivity.card(a);
        TextView big = MainActivity.mono(a, "— hPa", 32, MainActivity.ACCENT);
        TextView alt = MainActivity.mono(a, "Alt: — m", 22, MainActivity.TEXT);
        c.addView(big); c.addView(alt);
        if (s == null) c.addView(MainActivity.tv(a, "Barometer unavailable on this device", 13, MainActivity.WARN, false));
        body.addView(c);
        SensorEventListener l = new SensorEventListener() {
            public void onSensorChanged(SensorEvent e) {
                float p = e.values[0];
                float mAlt = SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, p);
                big.setText(String.format(Locale.US, "%.1f hPa", p));
                alt.setText(String.format(Locale.US, "Alt: %.1f m", mAlt));
            }
            public void onAccuracyChanged(Sensor se, int ac) {}
        };
        if (s != null) m.registerListener(l, s, SensorManager.SENSOR_DELAY_UI);
        a.setExitHook(() -> m.unregisterListener(l));
        return null;
    }

    private static View simpleSensor(MainActivity a, LinearLayout body, int type, String unit, String sub) {
        SensorManager m = sm(a);
        Sensor s = m.getDefaultSensor(type);
        LinearLayout c = MainActivity.card(a);
        TextView big = MainActivity.mono(a, "— " + unit, 38, MainActivity.ACCENT);
        big.setGravity(Gravity.CENTER);
        TextView info = MainActivity.tv(a, s == null ? "Sensor unavailable" : sub, 13, s == null ? MainActivity.WARN : MainActivity.MUTED, false);
        info.setGravity(Gravity.CENTER);
        c.addView(big); c.addView(info);
        body.addView(c);
        SensorEventListener l = new SensorEventListener() {
            public void onSensorChanged(SensorEvent e) {
                big.setText(String.format(Locale.US, "%.1f %s", e.values[0], unit));
            }
            public void onAccuracyChanged(Sensor se, int ac) {}
        };
        if (s != null) m.registerListener(l, s, SensorManager.SENSOR_DELAY_UI);
        a.setExitHook(() -> m.unregisterListener(l));
        return null;
    }
}
