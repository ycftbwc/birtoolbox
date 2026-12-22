package com.birtoolbox;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.graphics.pdf.PdfRenderer;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

class ToolsApps {
    // 1. Real Camera (photo capture JPEG -> DCIM/BirToolbox + front/rear + flash + zoom)
    static View camera(MainActivity a, LinearLayout body) {
        return cameraInternal(a, body, false);
    }

    // 2. Document Scanner (capture -> high-contrast B&W PNG -> Pictures/BirToolbox)
    static View docScanner(MainActivity a, LinearLayout body) {
        return cameraInternal(a, body, true);
    }

    private static View cameraInternal(MainActivity a, LinearLayout body, boolean docMode) {
        if (a.needPerm("android.permission.CAMERA", 31)) return null;
        LinearLayout wrap = MainActivity.col(a, 6);
        wrap.setPadding(a.dp(6), a.dp(6), a.dp(6), a.dp(6));
        TextureView tv = new TextureView(a);
        wrap.addView(tv, new LinearLayout.LayoutParams(-1, 0, 1f));

        TextView status = MainActivity.mono(a, docMode ? "Doc Scan (B&W)" : "Ready", 12, MainActivity.MUTED);
        status.setGravity(Gravity.CENTER);
        wrap.addView(status);

        SeekBar zoom = new SeekBar(a);
        zoom.setMax(30);
        wrap.addView(zoom);

        LinearLayout ctrl = MainActivity.row(a, 8);
        ctrl.setGravity(Gravity.CENTER);
        Button flip = MainActivity.btn(a, "↺ Flip", MainActivity.CARD2, MainActivity.TEXT);
        Button shutter = MainActivity.btn(a, docMode ? "SCAN" : "● PHOTO", MainActivity.ACCENT, MainActivity.BG);
        Button flash = MainActivity.btn(a, "⚡ Off", MainActivity.CARD2, MainActivity.WARN);
        ctrl.addView(flip, MainActivity.weight(1));
        ctrl.addView(shutter, MainActivity.weight(1.4f));
        ctrl.addView(flash, MainActivity.weight(1));
        wrap.addView(ctrl);

        final CameraManager cm = (CameraManager) a.getSystemService(Context.CAMERA_SERVICE);
        final int[] facing = {CameraCharacteristics.LENS_FACING_BACK};
        final boolean[] torchOn = {false};
        final CameraDevice[] dev = {null};
        final CameraCaptureSession[] sess = {null};
        final CaptureRequest.Builder[] prevReq = {null};
        final ImageReader[] reader = {null};
        final Rect[] active = {null};
        final Handler h = new Handler(Looper.getMainLooper());

        final Runnable closeCam = () -> {
            try { if (sess[0] != null) { sess[0].close(); sess[0] = null; } } catch (Exception ignored) {}
            try { if (dev[0] != null) { dev[0].close(); dev[0] = null; } } catch (Exception ignored) {}
            try { if (reader[0] != null) { reader[0].close(); reader[0] = null; } } catch (Exception ignored) {}
        };

        final Runnable openCam = () -> {
            closeCam.run();
            if (!tv.isAvailable()) return;
            String camId = findCam(cm, facing[0]);
            if (camId == null) { status.setText("No camera"); return; }
            try {
                CameraCharacteristics cc = cm.getCameraCharacteristics(camId);
                active[0] = cc.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
                reader[0] = ImageReader.newInstance(1280, 960, ImageFormat.JPEG, 2);
                reader[0].setOnImageAvailableListener(ir -> {
                    Image img = ir.acquireLatestImage();
                    if (img == null) return;
                    try {
                        ByteBuffer bb = img.getPlanes()[0].getBuffer();
                        byte[] bytes = new byte[bb.remaining()];
                        bb.get(bytes);
                        String fn = (docMode ? "SCAN_" : "IMG_") + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + (docMode ? ".png" : ".jpg");
                        if (docMode) {
                            Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                            Bitmap bw = toDocBw(bmp);
                            ByteArrayOutputStream bos = new ByteArrayOutputStream();
                            bw.compress(Bitmap.CompressFormat.PNG, 95, bos);
                            saveMedia(a, fn, "image/png", Environment.DIRECTORY_PICTURES + "/BirToolbox", bos.toByteArray());
                            bmp.recycle(); bw.recycle();
                        } else {
                            saveMedia(a, fn, "image/jpeg", Environment.DIRECTORY_DCIM + "/BirToolbox", bytes);
                        }
                        h.post(() -> { status.setText("Saved " + fn); a.toast("Saved " + fn); });
                    } catch (Exception e) {
                        h.post(() -> status.setText("Save err: " + e.getMessage()));
                    } finally { img.close(); }
                }, h);

                cm.openCamera(camId, new CameraDevice.StateCallback() {
                    public void onOpened(CameraDevice d) {
                        dev[0] = d;
                        try {
                            SurfaceTexture st = tv.getSurfaceTexture();
                            st.setDefaultBufferSize(1280, 960);
                            Surface sf = new Surface(st);
                            prevReq[0] = d.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                            prevReq[0].addTarget(sf);
                            d.createCaptureSession(Arrays.asList(sf, reader[0].getSurface()), new CameraCaptureSession.StateCallback() {
                                public void onConfigured(CameraCaptureSession s) {
                                    sess[0] = s;
                                    try { s.setRepeatingRequest(prevReq[0].build(), null, h); } catch (Exception ignored) {}
                                }
                                public void onConfigureFailed(CameraCaptureSession s) {}
                            }, h);
                        } catch (Exception ignored) {}
                    }
                    public void onDisconnected(CameraDevice d) { d.close(); }
                    public void onError(CameraDevice d, int e) { d.close(); }
                }, h);
            } catch (Exception e) { status.setText("Cam err"); }
        };

        zoom.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                if (active[0] == null || prevReq[0] == null || sess[0] == null) return;
                float f = 1f + p / 10f;
                int w = active[0].width(), hh = active[0].height();
                int nw = (int) (w / f), nh = (int) (hh / f);
                prevReq[0].set(CaptureRequest.SCALER_CROP_REGION, new Rect((w - nw) / 2, (hh - nh) / 2, (w + nw) / 2, (hh + nh) / 2));
                try { sess[0].setRepeatingRequest(prevReq[0].build(), null, h); } catch (Exception ignored) {}
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        flip.setOnClickListener(v -> {
            facing[0] = (facing[0] == CameraCharacteristics.LENS_FACING_BACK) ? CameraCharacteristics.LENS_FACING_FRONT : CameraCharacteristics.LENS_FACING_BACK;
            torchOn[0] = false; flash.setText("⚡ Off");
            openCam.run();
        });
        flash.setOnClickListener(v -> {
            if (prevReq[0] == null || sess[0] == null) return;
            torchOn[0] = !torchOn[0];
            flash.setText(torchOn[0] ? "⚡ On" : "⚡ Off");
            prevReq[0].set(CaptureRequest.FLASH_MODE, torchOn[0] ? CaptureRequest.FLASH_MODE_TORCH : CaptureRequest.FLASH_MODE_OFF);
            try { sess[0].setRepeatingRequest(prevReq[0].build(), null, h); } catch (Exception ignored) {}
        });
        shutter.setOnClickListener(v -> {
            if (dev[0] == null || sess[0] == null || reader[0] == null) return;
            try {
                CaptureRequest.Builder cap = dev[0].createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
                cap.addTarget(reader[0].getSurface());
                cap.set(CaptureRequest.FLASH_MODE, torchOn[0] ? CaptureRequest.FLASH_MODE_TORCH : CaptureRequest.FLASH_MODE_OFF);
                if (active[0] != null && prevReq[0] != null) {
                    Rect cr = prevReq[0].get(CaptureRequest.SCALER_CROP_REGION);
                    if (cr != null) cap.set(CaptureRequest.SCALER_CROP_REGION, cr);
                }
                sess[0].capture(cap.build(), null, h);
            } catch (Exception e) { status.setText("Capture err"); }
        });

        tv.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int hh) { openCam.run(); }
            public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int hh) {}
            public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { closeCam.run(); return true; }
            public void onSurfaceTextureUpdated(SurfaceTexture s) {}
        });
        a.setExitHook(closeCam);
        return wrap;
    }

    private static Bitmap toDocBw(Bitmap src) {
        Bitmap out = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0);
        float contrast = 2.0f, shift = -140f;
        ColorMatrix c2 = new ColorMatrix(new float[]{
            contrast, 0, 0, 0, shift,
            0, contrast, 0, 0, shift,
            0, 0, contrast, 0, shift,
            0, 0, 0, 1, 0
        });
        cm.postConcat(c2);
        Paint p = new Paint();
        p.setColorFilter(new ColorMatrixColorFilter(cm));
        cv.drawBitmap(src, 0, 0, p);
        return out;
    }

    private static String findCam(CameraManager cm, int facing) {
        try {
            for (String id : cm.getCameraIdList()) {
                Integer f = cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING);
                if (f != null && f == facing) return id;
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static Uri saveMedia(MainActivity a, String name, String mime, String relPath, byte[] bytes) throws Exception {
        ContentResolver cr = a.getContentResolver();
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        if (Build.VERSION.SDK_INT >= 29) v.put(MediaStore.MediaColumns.RELATIVE_PATH, relPath);
        Uri uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
        if (uri == null) throw new RuntimeException("MediaStore insert failed");
        try (OutputStream os = cr.openOutputStream(uri)) { os.write(bytes); }
        return uri;
    }

    // 3. Offline Gallery / Photos Viewer
    static View gallery(MainActivity a, LinearLayout body) {
        String perm = Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_IMAGES" : "android.permission.READ_EXTERNAL_STORAGE";
        if (a.needPerm(perm, 50)) return null;

        LinearLayout c = MainActivity.card(a);
        Button openAny = MainActivity.btn(a, "Open Photo Picker", MainActivity.ACCENT, MainActivity.BG);
        GridLayout grid = new GridLayout(a);
        grid.setColumnCount(3);
        c.addView(openAny);
        c.addView(grid);
        body.addView(c);

        a.setActivityResultCb((req, res, data) -> {
            if (req == 501 && res == Activity.RESULT_OK && data != null && data.getData() != null) {
                showImageViewer(a, data.getData(), "Image");
            }
        });
        openAny.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
            a.startActivityForResult(i, 501);
        });

        try (Cursor cur = a.getContentResolver().query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            new String[]{MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME},
            null, null, MediaStore.Images.Media.DATE_ADDED + " DESC")) {
            int count = 0;
            while (cur != null && cur.moveToNext() && count < 36) {
                long id = cur.getLong(0);
                String name = cur.getString(1);
                Uri uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id);
                ImageView iv = new ImageView(a);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setBackgroundColor(MainActivity.CARD2);
                new Thread(() -> {
                    Bitmap b = loadSampled(a, uri, 260);
                    if (b != null) a.runOnUiThread(() -> iv.setImageBitmap(b));
                }).start();
                iv.setOnClickListener(v -> showImageViewer(a, uri, name));
                GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
                glp.width = 0; glp.height = a.dp(106);
                glp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                glp.setMargins(a.dp(2), a.dp(2), a.dp(2), a.dp(2));
                grid.addView(iv, glp);
                count++;
            }
            if (count == 0) c.addView(MainActivity.tv(a, "No photos found on device.", 13, MainActivity.MUTED, false));
        } catch (Exception e) { c.addView(MainActivity.tv(a, "Gallery error: " + e.getMessage(), 13, MainActivity.WARN, false)); }
        return null;
    }

    static void showImageViewer(MainActivity a, Uri uri, String title) {
        a.openCustom("🖼 " + (title == null ? "Photo" : title), (act, body) -> {
            LinearLayout wrap = MainActivity.col(act, 8);
            wrap.setPadding(act.dp(6), act.dp(6), act.dp(6), act.dp(6));
            ImageView iv = new ImageView(act);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            wrap.addView(iv, new LinearLayout.LayoutParams(-1, 0, 1f));
            Bitmap[] cur = {loadSampled(act, uri, 1600)};
            if (cur[0] != null) iv.setImageBitmap(cur[0]);
            LinearLayout bar = MainActivity.row(act, 8);
            Button rot = MainActivity.btn(act, "↻ Rotate", MainActivity.CARD2, MainActivity.TEXT);
            Button bw = MainActivity.btn(act, "B&W Scan", MainActivity.CARD2, MainActivity.ACCENT);
            rot.setOnClickListener(v -> {
                if (cur[0] == null) return;
                Matrix m = new Matrix(); m.postRotate(90);
                cur[0] = Bitmap.createBitmap(cur[0], 0, 0, cur[0].getWidth(), cur[0].getHeight(), m, true);
                iv.setImageBitmap(cur[0]);
            });
            bw.setOnClickListener(v -> {
                if (cur[0] == null) return;
                cur[0] = toDocBw(cur[0]);
                iv.setImageBitmap(cur[0]);
            });
            bar.addView(rot, MainActivity.weight(1));
            bar.addView(bw, MainActivity.weight(1));
            wrap.addView(bar);
            return wrap;
        });
    }

    private static Bitmap loadSampled(MainActivity a, Uri uri, int maxDim) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream is = a.getContentResolver().openInputStream(uri)) { BitmapFactory.decodeStream(is, null, o); }
            int s = 1;
            while (Math.max(o.outWidth / s, o.outHeight / s) > maxDim) s *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options(); o2.inSampleSize = s;
            try (InputStream is = a.getContentResolver().openInputStream(uri)) { return BitmapFactory.decodeStream(is, null, o2); }
        } catch (Exception e) { return null; }
    }

    // 4. Offline Contacts Address Book (CRUD + search + tap to dial/SMS)
    static View contacts(MainActivity a, LinearLayout body) {
        LinearLayout add = MainActivity.card(a);
        EditText nameEt = MainActivity.input(a, "Name");
        EditText phoneEt = MainActivity.input(a, "Phone number");
        phoneEt.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        EditText noteEt = MainActivity.input(a, "Email / Note");
        Button save = MainActivity.btn(a, "+ Save Contact", MainActivity.ACCENT, MainActivity.BG);
        add.addView(nameEt); add.addView(phoneEt); add.addView(noteEt); add.addView(save);
        body.addView(add);

        EditText q = MainActivity.input(a, "Search contacts…");
        body.addView(q);
        LinearLayout list = MainActivity.col(a, 6);
        body.addView(list);

        final Runnable[] render = new Runnable[1];
        render[0] = () -> {
            list.removeAllViews();
            String raw = a.prefs("contacts").getString("all", "");
            if (raw.isEmpty()) { list.addView(MainActivity.tv(a, "No offline contacts yet.", 13, MainActivity.MUTED, false)); return; }
            String filter = q.getText().toString().trim().toLowerCase();
            String[] rows = raw.split("\n");
            for (int i = 0; i < rows.length; i++) {
                final int idx = i;
                String[] p = rows[i].split("\\|", -1);
                if (p.length < 2) continue;
                String nm = p[0], ph = p[1], nt = p.length > 2 ? p[2] : "";
                if (!filter.isEmpty() && !nm.toLowerCase().contains(filter) && !ph.contains(filter)) continue;
                LinearLayout card = MainActivity.card(a);
                card.addView(MainActivity.tv(a, nm, 16, MainActivity.TEXT, true));
                card.addView(MainActivity.mono(a, ph + (nt.isEmpty() ? "" : " · " + nt), 13, MainActivity.MUTED));
                LinearLayout r = MainActivity.row(a, 6);
                Button call = MainActivity.btn(a, "📞 Call", MainActivity.ACCENT2, MainActivity.BG);
                Button sms = MainActivity.btn(a, "💬 SMS", MainActivity.CARD2, MainActivity.TEXT);
                Button del = MainActivity.btn(a, "Delete", MainActivity.CARD2, MainActivity.DANGER);
                call.setOnClickListener(v -> a.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + ph))));
                sms.setOnClickListener(v -> a.startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + ph))));
                del.setOnClickListener(v -> {
                    StringBuilder sb = new StringBuilder();
                    for (int j = 0; j < rows.length; j++) if (j != idx) sb.append(rows[j]).append("\n");
                    a.prefs("contacts").edit().putString("all", sb.toString().trim()).apply();
                    render[0].run();
                });
                r.addView(call, MainActivity.weight(1));
                r.addView(sms, MainActivity.weight(1));
                r.addView(del, MainActivity.weight(1));
                card.addView(r);
                list.addView(card);
            }
        };
        save.setOnClickListener(v -> {
            String nm = nameEt.getText().toString().trim().replace("|", " ").replace("\n", " ");
            String ph = phoneEt.getText().toString().trim().replace("|", "").replace("\n", "");
            String nt = noteEt.getText().toString().trim().replace("|", " ").replace("\n", " ");
            if (nm.isEmpty() || ph.isEmpty()) { a.toast("Name & phone required"); return; }
            String cur = a.prefs("contacts").getString("all", "");
            a.prefs("contacts").edit().putString("all", (cur.isEmpty() ? "" : cur + "\n") + nm + "|" + ph + "|" + nt).apply();
            nameEt.setText(""); phoneEt.setText(""); noteEt.setText("");
            render[0].run();
        });
        q.addTextChangedListener(new MainActivity.SimpleWatcher(s -> render[0].run()));
        render[0].run();
        return null;
    }

    // 5. Offline Music / Audio Player
    static View musicPlayer(MainActivity a, LinearLayout body) {
        String perm = Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_AUDIO" : "android.permission.READ_EXTERNAL_STORAGE";
        if (a.needPerm(perm, 51)) return null;

        LinearLayout ctrl = MainActivity.card(a);
        TextView now = MainActivity.tv(a, "Select a track", 15, MainActivity.ACCENT, true);
        SeekBar seek = new SeekBar(a);
        LinearLayout r = MainActivity.row(a, 8);
        Button playPause = MainActivity.btn(a, "▶ / ❚❚", MainActivity.ACCENT, MainActivity.BG);
        Button stop = MainActivity.btn(a, "■ Stop", MainActivity.DANGER, MainActivity.TEXT);
        Button pick = MainActivity.btn(a, "Pick File", MainActivity.CARD2, MainActivity.TEXT);
        r.addView(playPause, MainActivity.weight(1));
        r.addView(stop, MainActivity.weight(1));
        r.addView(pick, MainActivity.weight(1));
        ctrl.addView(now); ctrl.addView(seek); ctrl.addView(r);
        body.addView(ctrl);

        final MediaPlayer[] mp = {null};
        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable updater = new Runnable() {
            public void run() {
                if (mp[0] != null) {
                    try {
                        seek.setMax(Math.max(1, mp[0].getDuration()));
                        seek.setProgress(mp[0].getCurrentPosition());
                    } catch (Exception ignored) {}
                }
                h.postDelayed(this, 400);
            }
        };
        updater.run();

        final java.util.function.BiConsumer<Uri, String> startTrack = (uri, label) -> {
            try {
                if (mp[0] != null) mp[0].release();
                mp[0] = new MediaPlayer();
                mp[0].setDataSource(a, uri);
                mp[0].prepare();
                mp[0].start();
                now.setText("♪ " + label);
            } catch (Exception e) { now.setText("Play error"); }
        };
        playPause.setOnClickListener(v -> {
            if (mp[0] == null) return;
            if (mp[0].isPlaying()) mp[0].pause(); else mp[0].start();
        });
        stop.setOnClickListener(v -> {
            if (mp[0] != null) { try { mp[0].stop(); mp[0].release(); } catch (Exception ignored) {} mp[0] = null; now.setText("Stopped"); }
        });
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { if (u && mp[0] != null) mp[0].seekTo(p); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        a.setActivityResultCb((req, res, data) -> {
            if (req == 511 && res == Activity.RESULT_OK && data != null && data.getData() != null) {
                startTrack.accept(data.getData(), data.getData().getLastPathSegment());
            }
        });
        pick.setOnClickListener(v -> a.startActivityForResult(
            new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*"), 511));

        LinearLayout list = MainActivity.card(a);
        try (Cursor cur = a.getContentResolver().query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            new String[]{MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE},
            null, null, MediaStore.Audio.Media.TITLE + " ASC")) {
            int n = 0;
            while (cur != null && cur.moveToNext() && n < 60) {
                long id = cur.getLong(0);
                String t = cur.getString(1);
                Uri u = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
                TextView row = MainActivity.tv(a, "♪ " + t, 14, MainActivity.TEXT, false);
                row.setPadding(0, a.dp(8), 0, a.dp(8));
                row.setOnClickListener(v -> startTrack.accept(u, t));
                list.addView(row); n++;
            }
            if (n == 0) list.addView(MainActivity.tv(a, "No audio files indexed. Use Pick File.", 13, MainActivity.MUTED, false));
        } catch (Exception ignored) {}
        body.addView(list);
        a.setExitHook(() -> {
            h.removeCallbacksAndMessages(null);
            if (mp[0] != null) { try { mp[0].release(); } catch (Exception ignored) {} mp[0] = null; }
        });
        return null;
    }

    // 6. Offline Video Player
    static View videoPlayer(MainActivity a, LinearLayout body) {
        LinearLayout wrap = MainActivity.col(a, 8);
        wrap.setPadding(a.dp(8), a.dp(8), a.dp(8), a.dp(8));
        Button pick = MainActivity.btn(a, "Open Video File", MainActivity.ACCENT, MainActivity.BG);
        VideoView vv = new VideoView(a);
        MediaController mc = new MediaController(a);
        vv.setMediaController(mc);
        mc.setAnchorView(vv);
        wrap.addView(pick);
        wrap.addView(vv, new LinearLayout.LayoutParams(-1, 0, 1f));
        a.setActivityResultCb((req, res, data) -> {
            if (req == 521 && res == Activity.RESULT_OK && data != null && data.getData() != null) {
                vv.setVideoURI(data.getData());
                vv.start();
            }
        });
        pick.setOnClickListener(v -> a.startActivityForResult(
            new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("video/*"), 521));
        a.setExitHook(vv::stopPlayback);
        return wrap;
    }

    // 7. Native Offline PDF Reader (android.graphics.pdf.PdfRenderer, zero deps)
    static View pdfReader(MainActivity a, LinearLayout body) {
        LinearLayout wrap = MainActivity.col(a, 6);
        wrap.setPadding(a.dp(6), a.dp(6), a.dp(6), a.dp(6));
        LinearLayout top = MainActivity.row(a, 6);
        Button open = MainActivity.btn(a, "Open PDF", MainActivity.ACCENT, MainActivity.BG);
        Button prev = MainActivity.btn(a, "◀", MainActivity.CARD2, MainActivity.TEXT);
        TextView pgTv = MainActivity.mono(a, "0 / 0", 13, MainActivity.TEXT);
        pgTv.setGravity(Gravity.CENTER);
        Button next = MainActivity.btn(a, "▶", MainActivity.CARD2, MainActivity.TEXT);
        top.addView(open, MainActivity.weight(1.3f));
        top.addView(prev, MainActivity.weight(0.7f));
        top.addView(pgTv, MainActivity.weight(1));
        top.addView(next, MainActivity.weight(0.7f));
        wrap.addView(top);

        ScrollView sv = new ScrollView(a);
        ImageView iv = new ImageView(a);
        iv.setAdjustViewBounds(true);
        iv.setBackgroundColor(Color.WHITE);
        sv.addView(iv);
        wrap.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        final PdfRenderer[] ren = {null};
        final ParcelFileDescriptor[] pfd = {null};
        final int[] pageIdx = {0};

        final Runnable closePdf = () -> {
            try { if (ren[0] != null) ren[0].close(); } catch (Exception ignored) {}
            try { if (pfd[0] != null) pfd[0].close(); } catch (Exception ignored) {}
            ren[0] = null; pfd[0] = null;
        };
        final Runnable showPage = () -> {
            if (ren[0] == null) return;
            PdfRenderer.Page pg = ren[0].openPage(pageIdx[0]);
            int w = Math.max(800, a.getResources().getDisplayMetrics().widthPixels);
            int hh = (int) ((float) w * pg.getHeight() / pg.getWidth());
            Bitmap bmp = Bitmap.createBitmap(w, hh, Bitmap.Config.ARGB_8888);
            bmp.eraseColor(Color.WHITE);
            pg.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            pg.close();
            iv.setImageBitmap(bmp);
            pgTv.setText((pageIdx[0] + 1) + " / " + ren[0].getPageCount());
        };

        a.setActivityResultCb((req, res, data) -> {
            if (req == 531 && res == Activity.RESULT_OK && data != null && data.getData() != null) {
                try {
                    closePdf.run();
                    pfd[0] = a.getContentResolver().openFileDescriptor(data.getData(), "r");
                    ren[0] = new PdfRenderer(pfd[0]);
                    pageIdx[0] = 0;
                    showPage.run();
                } catch (Exception e) { pgTv.setText("PDF error"); }
            }
        });
        open.setOnClickListener(v -> a.startActivityForResult(
            new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf"), 531));
        prev.setOnClickListener(v -> { if (ren[0] != null && pageIdx[0] > 0) { pageIdx[0]--; showPage.run(); } });
        next.setOnClickListener(v -> { if (ren[0] != null && pageIdx[0] < ren[0].getPageCount() - 1) { pageIdx[0]++; showPage.run(); } });
        a.setExitHook(closePdf);
        return wrap;
    }

    // 8. Paint / Whiteboard / Sketch (undo, colors, brush size, save PNG)
    static View paint(MainActivity a, LinearLayout body) {
        LinearLayout wrap = MainActivity.col(a, 6);
        wrap.setPadding(a.dp(6), a.dp(6), a.dp(6), a.dp(6));
        final List<Path> paths = new ArrayList<>();
        final List<Integer> colors = new ArrayList<>();
        final List<Float> widths = new ArrayList<>();
        final int[] curColor = {Color.WHITE};
        final float[] curW = {10f};

        View canvasView = new View(a) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            Path active;
            @Override
            protected void onDraw(Canvas cv) {
                cv.drawColor(0xFF0F172A);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                for (int i = 0; i < paths.size(); i++) {
                    p.setColor(colors.get(i));
                    p.setStrokeWidth(widths.get(i));
                    cv.drawPath(paths.get(i), p);
                }
            }
            @Override
            public boolean onTouchEvent(MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    active = new Path();
                    active.moveTo(e.getX(), e.getY());
                    paths.add(active); colors.add(curColor[0]); widths.add(curW[0]);
                } else if (e.getAction() == MotionEvent.ACTION_MOVE && active != null) {
                    active.lineTo(e.getX(), e.getY());
                }
                invalidate();
                return true;
            }
        };
        wrap.addView(canvasView, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout pal = MainActivity.row(a, 6);
        int[] cols = {Color.WHITE, 0xFF38BDF8, 0xFF22C55E, 0xFFF59E0B, 0xFFEF4444, 0xFF0F172A};
        String[] lbls = {"W", "B", "G", "Y", "R", "Eras"};
        for (int i = 0; i < cols.length; i++) {
            final int col = cols[i];
            Button cb = MainActivity.btn(a, lbls[i], col == Color.WHITE ? 0xFFE2E8F0 : col, col == Color.WHITE || col == 0xFFF59E0B ? Color.BLACK : Color.WHITE);
            cb.setOnClickListener(v -> { curColor[0] = col; curW[0] = (col == 0xFF0F172A) ? 34f : 10f; });
            pal.addView(cb, MainActivity.weight(1));
        }
        wrap.addView(pal);

        LinearLayout act = MainActivity.row(a, 6);
        Button undo = MainActivity.btn(a, "Undo", MainActivity.CARD2, MainActivity.TEXT);
        Button clear = MainActivity.btn(a, "Clear", MainActivity.DANGER, MainActivity.TEXT);
        Button save = MainActivity.btn(a, "Save PNG", MainActivity.ACCENT, MainActivity.BG);
        undo.setOnClickListener(v -> { if (!paths.isEmpty()) { int i = paths.size() - 1; paths.remove(i); colors.remove(i); widths.remove(i); canvasView.invalidate(); } });
        clear.setOnClickListener(v -> { paths.clear(); colors.clear(); widths.clear(); canvasView.invalidate(); });
        save.setOnClickListener(v -> {
            try {
                Bitmap b = Bitmap.createBitmap(canvasView.getWidth(), canvasView.getHeight(), Bitmap.Config.ARGB_8888);
                canvasView.draw(new Canvas(b));
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                b.compress(Bitmap.CompressFormat.PNG, 95, bos);
                String fn = "DRAW_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".png";
                saveMedia(a, fn, "image/png", Environment.DIRECTORY_PICTURES + "/BirToolbox", bos.toByteArray());
                a.toast("Saved " + fn);
            } catch (Exception e) { a.toast("Save err"); }
        });
        act.addView(undo, MainActivity.weight(1));
        act.addView(clear, MainActivity.weight(1));
        act.addView(save, MainActivity.weight(1));
        wrap.addView(act);
        return wrap;
    }

    // 9. Emergency / Safety ICE Card + Loud Siren
    static View safetyIce(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        c.addView(MainActivity.tv(a, "Medical ID (Offline ICE)", 16, MainActivity.DANGER, true));
        EditText blood = MainActivity.input(a, "Blood type (e.g. O+)");
        EditText allergies = MainActivity.input(a, "Allergies / Conditions");
        EditText icePhone = MainActivity.input(a, "Emergency contact phone");
        icePhone.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        blood.setText(a.prefs("ice").getString("blood", ""));
        allergies.setText(a.prefs("ice").getString("all", ""));
        icePhone.setText(a.prefs("ice").getString("ph", ""));

        LinearLayout r = MainActivity.row(a, 8);
        Button save = MainActivity.btn(a, "Save ICE", MainActivity.ACCENT, MainActivity.BG);
        Button dial = MainActivity.btn(a, "📞 Call ICE", MainActivity.ACCENT2, MainActivity.BG);
        save.setOnClickListener(v -> {
            a.prefs("ice").edit()
                .putString("blood", blood.getText().toString())
                .putString("all", allergies.getText().toString())
                .putString("ph", icePhone.getText().toString()).apply();
            a.toast("ICE saved");
        });
        dial.setOnClickListener(v -> {
            String ph = icePhone.getText().toString().trim();
            if (!ph.isEmpty()) a.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + ph)));
        });
        r.addView(save, MainActivity.weight(1)); r.addView(dial, MainActivity.weight(1));
        c.addView(blood); c.addView(allergies); c.addView(icePhone); c.addView(r);
        body.addView(c);

        LinearLayout s = MainActivity.card(a);
        s.addView(MainActivity.tv(a, "Emergency Siren / Whistle", 16, MainActivity.WARN, true));
        Button siren = MainActivity.btn(a, "🚨 START SIREN", MainActivity.DANGER, MainActivity.TEXT);
        final boolean[] on = {false};
        siren.setOnClickListener(v -> {
            on[0] = !on[0];
            siren.setText(on[0] ? "■ STOP SIREN" : "🚨 START SIREN");
            if (on[0]) {
                new Thread(() -> {
                    int sr = 44100;
                    AudioTrack at = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
                        .setAudioFormat(new AudioFormat.Builder().setSampleRate(sr).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setBufferSizeInBytes(4096).build();
                    at.play();
                    short[] buf = new short[1024]; double ph = 0, t = 0;
                    while (on[0]) {
                        double f = 900 + 600 * Math.sin(t * 6.0);
                        for (int i = 0; i < buf.length; i++) { buf[i] = (short) (Math.sin(ph) * 32000); ph += 2 * Math.PI * f / sr; }
                        t += (double) buf.length / sr;
                        at.write(buf, 0, buf.length);
                    }
                    try { at.stop(); at.release(); } catch (Exception ignored) {}
                }).start();
            }
        });
        s.addView(siren, MainActivity.lp(-1, a.dp(56)));
        body.addView(s);
        a.setExitHook(() -> on[0] = false);
        return null;
    }

    // 10. Offline Read Aloud (Android built-in TextToSpeech)
    static View ttsTool(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        EditText et = MainActivity.input(a, "Type text to speak offline…");
        et.setMinLines(4);
        SeekBar rate = new SeekBar(a); rate.setMax(20); rate.setProgress(10);
        TextView rLbl = MainActivity.tv(a, "Speed: 1.0×", 12, MainActivity.MUTED, false);
        rate.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { rLbl.setText(String.format(Locale.US, "Speed: %.1f×", Math.max(0.4f, p / 10f))); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        Button speak = MainActivity.btn(a, "🔊 Speak", MainActivity.ACCENT, MainActivity.BG);
        Button stop = MainActivity.btn(a, "Stop", MainActivity.CARD2, MainActivity.TEXT);
        final TextToSpeech[] tts = {null};
        tts[0] = new TextToSpeech(a, status -> {});
        speak.setOnClickListener(v -> {
            if (tts[0] == null) return;
            tts[0].setSpeechRate(Math.max(0.4f, rate.getProgress() / 10f));
            tts[0].speak(et.getText().toString(), TextToSpeech.QUEUE_FLUSH, null, "bt_tts");
        });
        stop.setOnClickListener(v -> { if (tts[0] != null) tts[0].stop(); });
        LinearLayout r = MainActivity.row(a, 8);
        r.addView(speak, MainActivity.weight(1)); r.addView(stop, MainActivity.weight(1));
        c.addView(et); c.addView(rLbl); c.addView(rate); c.addView(r);
        body.addView(c);
        a.setExitHook(() -> { if (tts[0] != null) { tts[0].stop(); tts[0].shutdown(); } });
        return null;
    }
}
