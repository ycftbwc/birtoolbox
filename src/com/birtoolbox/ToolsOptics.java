package com.birtoolbox;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Locale;

class ToolsOptics {
    // 1. Flashlight, SOS Morse & Screen Light
    static View flashlight(MainActivity a, LinearLayout body) {
        CameraManager cm = (CameraManager) a.getSystemService(Context.CAMERA_SERVICE);
        String camId = findCamera(cm, CameraCharacteristics.LENS_FACING_BACK);
        final boolean[] on = {false}, sos = {false};
        Handler h = new Handler(Looper.getMainLooper());

        LinearLayout c = MainActivity.card(a);
        Button torch = MainActivity.btn(a, "TORCH: OFF", MainActivity.CARD2, MainActivity.TEXT);
        torch.setTextSize(20);
        Button sosBtn = MainActivity.btn(a, "SOS Strobe: OFF", MainActivity.CARD2, MainActivity.WARN);
        View screenLight = new View(a);
        screenLight.setBackgroundColor(Color.WHITE);
        Button whiteBtn = MainActivity.btn(a, "Toggle Screen Light", MainActivity.ACCENT, MainActivity.BG);
        screenLight.setVisibility(View.GONE);

        Runnable setTorch = () -> {
            if (camId == null) return;
            try { cm.setTorchMode(camId, on[0]); } catch (Exception ignored) {}
        };
        int[] pattern = {200, 200, 200, 200, 200, 400, 600, 200, 600, 200, 600, 400, 200, 200, 200, 200, 200, 1000};
        final int[] pi = {0};
        Runnable sosLoop = new Runnable() {
            public void run() {
                if (!sos[0]) return;
                on[0] = (pi[0] % 2 == 0);
                setTorch.run();
                int delay = pattern[pi[0] % pattern.length];
                pi[0]++;
                h.postDelayed(this, delay);
            }
        };

        torch.setOnClickListener(v -> {
            sos[0] = false; sosBtn.setText("SOS Strobe: OFF");
            on[0] = !on[0]; setTorch.run();
            torch.setText(on[0] ? "TORCH: ON" : "TORCH: OFF");
            torch.setBackground(MainActivity.roundRect(on[0] ? MainActivity.ACCENT : MainActivity.CARD2, 10));
            torch.setTextColor(on[0] ? MainActivity.BG : MainActivity.TEXT);
        });
        sosBtn.setOnClickListener(v -> {
            sos[0] = !sos[0];
            sosBtn.setText(sos[0] ? "SOS Strobe: ON" : "SOS Strobe: OFF");
            if (sos[0]) { pi[0] = 0; sosLoop.run(); } else { on[0] = false; setTorch.run(); }
        });
        whiteBtn.setOnClickListener(v -> screenLight.setVisibility(screenLight.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
        c.addView(torch, MainActivity.lp(-1, a.dp(64)));
        c.addView(sosBtn);
        c.addView(whiteBtn);
        c.addView(screenLight, MainActivity.lp(-1, a.dp(240)));
        body.addView(c);
        a.setExitHook(() -> { sos[0] = false; h.removeCallbacksAndMessages(null); on[0] = false; setTorch.run(); });
        return null;
    }

    // 2. Magnifier (Back Camera2 + Digital Zoom)
    static View magnifier(MainActivity a, LinearLayout body) {
        return cameraTool(a, body, CameraCharacteristics.LENS_FACING_BACK, true);
    }

    // 3. Mirror (Front Camera2)
    static View mirror(MainActivity a, LinearLayout body) {
        return cameraTool(a, body, CameraCharacteristics.LENS_FACING_FRONT, false);
    }

    private static View cameraTool(MainActivity a, LinearLayout body, int facing, boolean zoomable) {
        if (a.needPerm("android.permission.CAMERA", 30)) return null;
        LinearLayout wrap = MainActivity.col(a, 8);
        wrap.setPadding(a.dp(8), a.dp(8), a.dp(8), a.dp(8));
        TextureView tv = new TextureView(a);
        wrap.addView(tv, new LinearLayout.LayoutParams(-1, 0, 1f));

        final CameraDevice[] dev = {null};
        final CameraCaptureSession[] sess = {null};
        final CaptureRequest.Builder[] req = {null};
        final Rect[] active = {null};

        if (zoomable) {
            SeekBar z = new SeekBar(a);
            z.setMax(30);
            z.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar s, int p, boolean u) {
                    if (active[0] == null || req[0] == null || sess[0] == null) return;
                    float factor = 1f + p / 10f;
                    int w = active[0].width(), h = active[0].height();
                    int nw = (int) (w / factor), nh = (int) (h / factor);
                    int dx = (w - nw) / 2, dy = (h - nh) / 2;
                    req[0].set(CaptureRequest.SCALER_CROP_REGION, new Rect(dx, dy, dx + nw, dy + nh));
                    try { sess[0].setRepeatingRequest(req[0].build(), null, null); } catch (Exception ignored) {}
                }
                public void onStartTrackingTouch(SeekBar s) {}
                public void onStopTrackingTouch(SeekBar s) {}
            });
            wrap.addView(MainActivity.tv(a, "Zoom (1× – 4×)", 12, MainActivity.MUTED, false));
            wrap.addView(z);
        }

        CameraManager cm = (CameraManager) a.getSystemService(Context.CAMERA_SERVICE);
        String camId = findCamera(cm, facing);
        tv.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
                if (camId == null) return;
                try {
                    active[0] = cm.getCameraCharacteristics(camId).get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
                    cm.openCamera(camId, new CameraDevice.StateCallback() {
                        public void onOpened(CameraDevice d) {
                            dev[0] = d;
                            try {
                                Surface sf = new Surface(st);
                                req[0] = d.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                                req[0].addTarget(sf);
                                d.createCaptureSession(Collections.singletonList(sf), new CameraCaptureSession.StateCallback() {
                                    public void onConfigured(CameraCaptureSession s) {
                                        sess[0] = s;
                                        try { s.setRepeatingRequest(req[0].build(), null, null); } catch (Exception ignored) {}
                                    }
                                    public void onConfigureFailed(CameraCaptureSession s) {}
                                }, null);
                            } catch (Exception ignored) {}
                        }
                        public void onDisconnected(CameraDevice d) { d.close(); }
                        public void onError(CameraDevice d, int e) { d.close(); }
                    }, null);
                } catch (Exception ignored) {}
            }
            public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) {}
            public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { return true; }
            public void onSurfaceTextureUpdated(SurfaceTexture s) {}
        });
        a.setExitHook(() -> {
            try { if (sess[0] != null) sess[0].close(); } catch (Exception ignored) {}
            try { if (dev[0] != null) dev[0].close(); } catch (Exception ignored) {}
        });
        return wrap;
    }

    // 4. Color Picker (RGB sliders + HEX copy)
    static View colorPicker(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        View swatch = new View(a);
        TextView hexTv = MainActivity.mono(a, "#38BDF8  rgb(56, 189, 248)", 16, MainActivity.TEXT);
        hexTv.setGravity(Gravity.CENTER);
        SeekBar rB = new SeekBar(a), gB = new SeekBar(a), bB = new SeekBar(a);
        rB.setMax(255); gB.setMax(255); bB.setMax(255);
        rB.setProgress(56); gB.setProgress(189); bB.setProgress(248);

        Runnable upd = () -> {
            int col = Color.rgb(rB.getProgress(), gB.getProgress(), bB.getProgress());
            swatch.setBackground(MainActivity.roundRect(col, 14));
            hexTv.setText(String.format(Locale.US, "#%02X%02X%02X  rgb(%d, %d, %d)",
                rB.getProgress(), gB.getProgress(), bB.getProgress(),
                rB.getProgress(), gB.getProgress(), bB.getProgress()));
        };
        SeekBar.OnSeekBarChangeListener l = new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { upd.run(); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        };
        rB.setOnSeekBarChangeListener(l); gB.setOnSeekBarChangeListener(l); bB.setOnSeekBarChangeListener(l);
        Button cp = MainActivity.btn(a, "Copy HEX", MainActivity.ACCENT, MainActivity.BG);
        cp.setOnClickListener(v -> ToolsProductivity.copyText(a, hexTv.getText().toString().substring(0, 7)));

        c.addView(swatch, MainActivity.lp(-1, a.dp(120)));
        c.addView(hexTv);
        c.addView(MainActivity.tv(a, "Red", 12, MainActivity.DANGER, true)); c.addView(rB);
        c.addView(MainActivity.tv(a, "Green", 12, MainActivity.ACCENT2, true)); c.addView(gB);
        c.addView(MainActivity.tv(a, "Blue", 12, MainActivity.ACCENT, true)); c.addView(bB);
        c.addView(cp);
        upd.run();
        body.addView(c);
        return null;
    }

    // 5. Pure-Java Offline QR Code Generator (Version 1-L to 4-L, Byte mode, zero deps)
    static View qrGenerator(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        EditText et = MainActivity.input(a, "Text or URL (up to 78 bytes)");
        et.setText("https://github.com/ycftbwc/birtoolbox");
        Button gen = MainActivity.btn(a, "Generate QR", MainActivity.ACCENT, MainActivity.BG);
        ImageView iv = new ImageView(a);
        iv.setBackgroundColor(Color.WHITE);
        TextView info = MainActivity.mono(a, "", 12, MainActivity.MUTED);
        Runnable render = () -> {
            byte[] data = et.getText().toString().getBytes(StandardCharsets.UTF_8);
            try {
                boolean[][] m = QrTiny.encode(data);
                int n = m.length, q = 2, scale = 12;
                Bitmap bmp = Bitmap.createBitmap((n + 2 * q) * scale, (n + 2 * q) * scale, Bitmap.Config.RGB_565);
                Canvas cv = new Canvas(bmp);
                cv.drawColor(Color.WHITE);
                Paint p = new Paint(); p.setColor(Color.BLACK);
                for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
                    if (m[y][x]) cv.drawRect((x + q) * scale, (y + q) * scale, (x + q + 1) * scale, (y + q + 1) * scale, p);
                }
                iv.setImageBitmap(bmp);
                info.setText(n + "×" + n + " modules · " + data.length + " bytes (EC-L)");
            } catch (Exception e) { info.setText(e.getMessage()); }
        };
        gen.setOnClickListener(v -> render.run());
        c.addView(et); c.addView(gen); c.addView(iv, MainActivity.lp(-1, a.dp(280))); c.addView(info);
        render.run();
        body.addView(c);
        return null;
    }

    private static String findCamera(CameraManager cm, int facing) {
        try {
            for (String id : cm.getCameraIdList()) {
                Integer f = cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING);
                if (f != null && f == facing) return id;
            }
        } catch (Exception ignored) {}
        return null;
    }

    // Minimal ISO/IEC 18004 QR Encoder (Byte mode, Level L, Version 1..4)
    static class QrTiny {
        private static final int[] DATA_CAP = {0, 17, 32, 53, 78};
        private static final int[] TOTAL_DC = {0, 19, 34, 55, 80};
        private static final int[] EC_CW = {0, 7, 10, 15, 20};
        private static final int[] ALIGN = {0, -1, 18, 22, 26};
        private static final int[] EXP = new int[512], LOG = new int[256];
        static {
            int x = 1;
            for (int i = 0; i < 255; i++) { EXP[i] = x; LOG[x] = i; x <<= 1; if (x >= 256) x ^= 0x11d; }
            for (int i = 255; i < 512; i++) EXP[i] = EXP[i - 255];
        }
        static int gfMul(int a, int b) { return (a == 0 || b == 0) ? 0 : EXP[LOG[a] + LOG[b]]; }
        static byte[] rsEc(byte[] data, int ecLen) {
            int[] gen = {1};
            for (int i = 0; i < ecLen; i++) {
                int[] ng = new int[gen.length + 1];
                for (int j = 0; j < gen.length; j++) {
                    ng[j] ^= gen[j];
                    ng[j + 1] ^= gfMul(gen[j], EXP[i]);
                }
                gen = ng;
            }
            int[] rem = new int[ecLen];
            for (byte b : data) {
                int factor = (b & 0xFF) ^ rem[0];
                System.arraycopy(rem, 1, rem, 0, ecLen - 1);
                rem[ecLen - 1] = 0;
                for (int j = 0; j < ecLen; j++) rem[j] ^= gfMul(gen[j + 1], factor);
            }
            byte[] out = new byte[ecLen];
            for (int i = 0; i < ecLen; i++) out[i] = (byte) rem[i];
            return out;
        }
        static boolean[][] encode(byte[] msg) {
            int ver = 0;
            for (int v = 1; v <= 4; v++) if (msg.length <= DATA_CAP[v]) { ver = v; break; }
            if (ver == 0) throw new IllegalArgumentException("Too long (max 78 bytes)");
            int dc = TOTAL_DC[ver], ecLen = EC_CW[ver];
            int[] bits = new int[(dc + ecLen) * 8]; int bp = 0;
            bp = put(bits, bp, 0b0100, 4); // byte mode
            bp = put(bits, bp, msg.length, 8);
            for (byte b : msg) bp = put(bits, bp, b & 0xFF, 8);
            for (int i = 0; i < 4 && bp < dc * 8; i++) bp = put(bits, bp, 0, 1);
            while (bp % 8 != 0) bp = put(bits, bp, 0, 1);
            int pad = 0xEC;
            while (bp < dc * 8) { bp = put(bits, bp, pad, 8); pad = (pad == 0xEC) ? 0x11 : 0xEC; }
            byte[] dataCw = new byte[dc];
            for (int i = 0; i < dc; i++) {
                int v = 0; for (int k = 0; k < 8; k++) v = (v << 1) | bits[i * 8 + k];
                dataCw[i] = (byte) v;
            }
            byte[] ec = rsEc(dataCw, ecLen);
            byte[] all = new byte[dc + ecLen];
            System.arraycopy(dataCw, 0, all, 0, dc);
            System.arraycopy(ec, 0, all, dc, ecLen);

            int n = 17 + 4 * ver;
            boolean[][] m = new boolean[n][n], fn = new boolean[n][n];
            finder(m, fn, 0, 0); finder(m, fn, n - 7, 0); finder(m, fn, 0, n - 7);
            for (int i = 8; i < n - 8; i++) { set(m, fn, 6, i, i % 2 == 0); set(m, fn, i, 6, i % 2 == 0); }
            if (ALIGN[ver] > 0) align(m, fn, ALIGN[ver], ALIGN[ver]);
            set(m, fn, n - 8, 8, true);
            for (int i = 0; i < 9; i++) { if (i != 6) { fn[8][i] = true; fn[i][8] = true; } }
            for (int i = 0; i < 8; i++) { fn[8][n - 1 - i] = true; fn[n - 1 - i][8] = true; }

            int bitIdx = 0, totalBits = all.length * 8;
            boolean up = true;
            for (int x = n - 1; x >= 1; x -= 2) {
                if (x == 6) x--;
                for (int r = 0; r < n; r++) {
                    int y = up ? (n - 1 - r) : r;
                    for (int k = 0; k < 2; k++) {
                        int cx = x - k;
                        if (!fn[y][cx]) {
                            boolean bit = false;
                            if (bitIdx < totalBits) bit = ((all[bitIdx / 8] >> (7 - (bitIdx % 8))) & 1) == 1;
                            if ((y + cx) % 2 == 0) bit = !bit; // mask 0
                            m[y][cx] = bit; bitIdx++;
                        }
                    }
                }
                up = !up;
            }
            // Format info for EC-L (01), mask 0 (000) -> 0x77C4
            int fmt = 0x77C4;
            for (int i = 0; i <= 5; i++) m[8][i] = ((fmt >> (14 - i)) & 1) == 1;
            m[8][7] = ((fmt >> 8) & 1) == 1;
            m[8][8] = ((fmt >> 7) & 1) == 1;
            m[7][8] = ((fmt >> 6) & 1) == 1;
            for (int i = 0; i < 6; i++) m[5 - i][8] = ((fmt >> (5 - i)) & 1) == 1;
            for (int i = 0; i < 8; i++) m[8][n - 1 - i] = ((fmt >> i) & 1) == 1;
            for (int i = 0; i < 7; i++) m[n - 7 + i][8] = ((fmt >> (14 - i)) & 1) == 1;
            return m;
        }
        static int put(int[] b, int p, int v, int len) {
            for (int i = len - 1; i >= 0; i--) b[p++] = (v >> i) & 1;
            return p;
        }
        static void set(boolean[][] m, boolean[][] f, int y, int x, boolean v) { m[y][x] = v; f[y][x] = true; }
        static void finder(boolean[][] m, boolean[][] f, int oy, int ox) {
            for (int y = -1; y <= 7; y++) for (int x = -1; x <= 7; x++) {
                int py = oy + y, px = ox + x;
                if (py < 0 || px < 0 || py >= m.length || px >= m.length) continue;
                boolean blk = (y >= 0 && y <= 6 && x >= 0 && x <= 6) && (y == 0 || y == 6 || x == 0 || x == 6 || (y >= 2 && y <= 4 && x >= 2 && x <= 4));
                set(m, f, py, px, blk);
            }
        }
        static void align(boolean[][] m, boolean[][] f, int cy, int cx) {
            for (int y = -2; y <= 2; y++) for (int x = -2; x <= 2; x++) {
                boolean blk = Math.max(Math.abs(y), Math.abs(x)) != 1;
                set(m, f, cy + y, cx + x, blk);
            }
        }
    }
}
