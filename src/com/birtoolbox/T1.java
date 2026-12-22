package com.birtoolbox;

import static com.birtoolbox.MainActivity.*;
import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.hardware.camera2.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.speech.tts.TextToSpeech;
import android.telephony.SmsManager;
import android.text.*;
import android.util.*;
import android.util.Base64;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.zip.*;
import javax.crypto.*;
import javax.crypto.spec.*;

class T1 {
    static View phone(MainActivity a, LinearLayout body) {
        LinearLayout c = crd(a); EditText numEt = et(a, "Enter phone number"); numEt.setInputType(InputType.TYPE_CLASS_PHONE); numEt.setTextSize(20);
        String[][] ks = {{"1","2","3"},{"4","5","6"},{"7","8","9"},{"*","0","#"}};
        int[][] dt = {{697,1209},{697,1336},{697,1477},{770,1209},{770,1336},{770,1477},{852,1209},{852,1336},{852,1477},{941,1209},{941,1336},{941,1477}};
        GridLayout g = new GridLayout(a); g.setColumnCount(3);
        for (int i = 0; i < 12; i++) { final String k = ks[i/3][i%3]; final int f1 = dt[i][0], f2 = dt[i][1]; Button b = bt(a, k, CARD2, TXT); b.setTextSize(18); b.setOnClickListener(v -> { numEt.append(k); dtmf(f1, f2); }); addGrid(a, g, b, a.dp(46), 3); }
        Button call = bt(a, "📞 Call", OK, BG), dial = bt(a, "Dialer", ACC, BG), bk = bt(a, "⌫", CARD2, TXT), sys = bt(a, "Sys Log", CARD2, MUT);
        addAll(c, numEt, g, rowWt(a, new View[]{call, dial, bk, sys}, 1.2f, 1, 0.7f, 1));
        TextView ltv = mo(a, a.sp("calllog").getString("h", "No calls yet."), 12, MUT);
        addAll(body, c, addAll(crd(a), tv(a, "Call Log", 14, ACC, true), ltv));
        Runnable logC = () -> { String n = numEt.getText().toString().trim(); if (n.isEmpty()) return; String cur = new SimpleDateFormat("MM-dd HH:mm", Locale.US).format(new Date()) + "  " + n + "\n" + a.sp("calllog").getString("h", ""); if (cur.length() > 800) cur = cur.substring(0, 800); a.sp("calllog").edit().putString("h", cur).apply(); ltv.setText(cur); };
        call.setOnClickListener(v -> { String n = numEt.getText().toString().trim(); if (n.isEmpty()) return; logC.run(); a.startActivity(new Intent(a.checkSelfPermission("android.permission.CALL_PHONE") == 0 ? Intent.ACTION_CALL : Intent.ACTION_DIAL, Uri.parse("tel:" + n))); });
        dial.setOnClickListener(v -> { logC.run(); a.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + numEt.getText().toString().trim()))); });
        bk.setOnClickListener(v -> { Editable e = numEt.getText(); if (e.length() > 0) e.delete(e.length() - 1, e.length()); });
        sys.setOnClickListener(v -> {
            if (a.needPerm("android.permission.READ_CALL_LOG", 61)) return; StringBuilder sb = new StringBuilder();
            try (Cursor cur = a.getContentResolver().query(CallLog.Calls.CONTENT_URI, new String[]{"number","duration","type"}, null, null, "date DESC")) {
                int n = 0; while (cur != null && cur.moveToNext() && n++ < 15) sb.append(cur.getInt(2)==3?"✗ ":cur.getInt(2)==2?"↗ ":"↙ ").append(cur.getString(0)).append(" (").append(cur.getInt(1)).append("s)\n");
            } catch (Exception e) { sb.append("Read err"); } ltv.setText(sb.length() == 0 ? "Empty" : sb.toString());
        });
        return null;
    }
    private static void dtmf(int f1, int f2) {
        new Thread(() -> {
            int sr = 16000, len = 1400; short[] buf = new short[len];
            for (int i = 0; i < len; i++) buf[i] = (short) ((Math.sin(2 * Math.PI * f1 * i / sr) + Math.sin(2 * Math.PI * f2 * i / sr)) * 9000);
            AudioTrack at = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(13).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(sr).setEncoding(2).setChannelMask(4).build()).setBufferSizeInBytes(len * 2).build();
            at.play(); at.write(buf, 0, len); try { Thread.sleep(100); at.stop(); at.release(); } catch (Exception ignored) {}
        }).start();
    }

    static View messages(MainActivity a, LinearLayout body) {
        EditText to = et(a, "Phone number"); to.setInputType(InputType.TYPE_CLASS_PHONE); EditText msg = et(a, "Message…"); msg.setMinLines(3);
        Button snd = bt(a, "Send SMS", ACC, BG), app = bt(a, "SMS App", CARD2, TXT), inb = bt(a, "Inbox", CARD2, OK);
        TextView tv = mo(a, a.sp("sms").getString("h", "Sent / Inbox appears here."), 12, TXT);
        addAll(body, addAll(crd(a), to, msg, rowWt(a, new View[]{snd, app, inb})), addAll(crd(a), tv));
        snd.setOnClickListener(v -> {
            String ph = to.getText().toString().trim(), tx = msg.getText().toString().trim(); if (ph.isEmpty() || tx.isEmpty() || a.needPerm("android.permission.SEND_SMS", 62)) return;
            try { (Build.VERSION.SDK_INT >= 31 ? a.getSystemService(SmsManager.class) : SmsManager.getDefault()).sendTextMessage(ph, null, tx, null, null);
                String h = "→ " + ph + ": " + tx + "\n" + a.sp("sms").getString("h", ""); a.sp("sms").edit().putString("h", h.substring(0, Math.min(900, h.length()))).apply(); tv.setText(h); msg.setText(""); a.toast("Sent");
            } catch (Exception e) { a.toast("SMS err"); }
        });
        app.setOnClickListener(v -> a.startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + to.getText().toString().trim())).putExtra("sms_body", msg.getText().toString())));
        inb.setOnClickListener(v -> {
            if (a.needPerm("android.permission.READ_SMS", 63)) return; StringBuilder sb = new StringBuilder();
            try (Cursor cur = a.getContentResolver().query(Uri.parse("content://sms/inbox"), new String[]{"address","body"}, null, null, "date DESC")) {
                int n = 0; while (cur != null && cur.moveToNext() && n++ < 15) sb.append("← ").append(cur.getString(0)).append(": ").append(cur.getString(1)).append("\n\n");
            } catch (Exception e) { sb.append("Inbox err"); } tv.setText(sb.length() == 0 ? "No SMS" : sb.toString());
        });
        return null;
    }

    static View contacts(MainActivity a, LinearLayout body) {
        Button imp = bt(a, "Import Phone", CARD2, ACC), exp = bt(a, "Export .vcf", CARD2, OK);
        body.addView(rowWt(a, new View[]{imp, exp}));
        crud(a, body, "contacts", new String[]{"Name", "Phone", "Email / Note"}, true, (p, card) -> {
            String nm = p[0], ph = p.length > 1 ? p[1] : "", nt = p.length > 2 ? p[2] : "";
            Button call = bt(a, "📞 Call", OK, BG), sms = bt(a, "💬 SMS", CARD2, TXT);
            call.setOnClickListener(v -> a.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + ph))));
            sms.setOnClickListener(v -> a.startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + ph))));
            addAll(card, tv(a, nm, 15, TXT, true), mo(a, ph + (nt.isEmpty() ? "" : " · " + nt), 12, MUT), rowWt(a, new View[]{call, sms}));
        }, null);
        imp.setOnClickListener(v -> {
            if (a.needPerm("android.permission.READ_CONTACTS", 64)) return;
            StringBuilder sb = new StringBuilder(a.sp("contacts").getString("all", "")); int n = 0;
            try (Cursor cur = a.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, new String[]{"display_name","data1"}, null, null, null)) {
                while (cur != null && cur.moveToNext() && n < 200) { if (sb.length() > 0) sb.append("\n"); sb.append(cur.getString(0).replace("|"," ")).append("|").append(cur.getString(1).replace("|","")).append("|"); n++; }
            } catch (Exception ignored) {} a.sp("contacts").edit().putString("all", sb.toString()).apply(); a.toast("Imported " + n); a.openByName("Contacts");
        });
        exp.setOnClickListener(v -> {
            try { StringBuilder vcf = new StringBuilder(); for (String r : a.sp("contacts").getString("all", "").split("\n")) { String[] p = r.split("\\|", -1); if (p.length >= 2 && !p[0].isEmpty()) vcf.append("BEGIN:VCARD\nVERSION:3.0\nFN:").append(p[0]).append("\nTEL:").append(p[1]).append("\nEND:VCARD\n"); }
                File f = new File(a.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "contacts.vcf"); try (FileOutputStream fos = new FileOutputStream(f)) { fos.write(vcf.toString().getBytes(StandardCharsets.UTF_8)); } a.toast("Saved " + f.getName());
            } catch (Exception e) { a.toast("Err"); }
        });
        return null;
    }

    static View mail(MainActivity a, LinearLayout body) {
        Button openEml = bt(a, "Open .eml File", CARD2, ACC); TextView emlTv = mo(a, "", 12, TXT);
        openEml.setOnClickListener(v -> a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 502));
        a.setRes((q, r, d) -> { if (q == 502 && r == -1 && d != null && d.getData() != null) try (InputStream is = a.getContentResolver().openInputStream(d.getData())) { byte[] b = new byte[16384]; int n = is.read(b); emlTv.setText(n > 0 ? new String(b, 0, n, StandardCharsets.UTF_8) : "Empty"); } catch (Exception e) { emlTv.setText("Read err"); } });
        addAll(body, openEml, emlTv);
        crud(a, body, "mail", new String[]{"To (email)", "Subject", "Body"}, true, (p, card) -> {
            String to = p[0], sub = p.length > 1 ? p[1] : "", bd = p.length > 2 ? p[2] : "";
            Button snd = bt(a, "Send via Mail App", ACC, BG); snd.setOnClickListener(v -> a.startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Uri.encode(to))).putExtra(Intent.EXTRA_SUBJECT, sub).putExtra(Intent.EXTRA_TEXT, bd)));
            addAll(card, tv(a, sub.isEmpty() ? "(No subject)" : sub, 15, TXT, true), mo(a, "To: " + to + "\n" + bd, 12, MUT), snd);
        }, null);
        return null;
    }

    private static final String MC_A = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final String[] MC_C = {".-","-...","-.-.","-..",".","..-.","--.","....","..",".---","-.-",".-..","--","-.","---",".--.","--.-",".-.","...","-","..-","...-",".--","-..-","-.--","--..","-----",".----","..---","...--","....-",".....","-....","--...","---..","----."};
    static View morse(MainActivity a, LinearLayout body) {
        EditText in = et(a, "Text or Morse"); in.setText("SOS"); TextView out = mo(a, "", 16, ACC); out.setTextIsSelectable(true);
        Button enc = bt(a, "To Morse", ACC, BG), dec = bt(a, "To Text", CARD2, TXT), tx = bt(a, "⚡ Transmit", WARN, BG);
        body.addView(addAll(crd(a), in, rowWt(a, new View[]{enc, dec, tx}), out)); boolean[] run = {false};
        enc.setOnClickListener(v -> { StringBuilder sb = new StringBuilder(); for (char ch : in.getText().toString().toUpperCase(Locale.US).toCharArray()) { if (ch == ' ') sb.append("/ "); else { int ix = MC_A.indexOf(ch); if (ix >= 0) sb.append(MC_C[ix]).append(" "); } } out.setText(sb.toString().trim()); });
        dec.setOnClickListener(v -> { StringBuilder sb = new StringBuilder(); for (String tok : in.getText().toString().trim().split("\\s+")) { if (tok.equals("/")) sb.append(" "); else for (int i = 0; i < MC_C.length; i++) if (MC_C[i].equals(tok)) { sb.append(MC_A.charAt(i)); break; } } out.setText(sb.toString()); });
        enc.performClick();
        tx.setOnClickListener(v -> {
            if (run[0]) { run[0] = false; tx.setText("⚡ Transmit"); return; }
            String code = out.getText().toString(); if (code.isEmpty()) return; run[0] = true; tx.setText("■ Stop");
            new Thread(() -> {
                CameraManager cm = (CameraManager) a.getSystemService(Context.CAMERA_SERVICE); String cid = null; try { for (String id : cm.getCameraIdList()) if (Objects.equals(cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING), 1)) cid = id; } catch (Exception ignored) {}
                Vibrator vib = (Vibrator) a.getSystemService(Context.VIBRATOR_SERVICE);
                for (char ch : code.toCharArray()) {
                    if (!run[0]) break; int ms = ch == '.' ? 140 : ch == '-' ? 420 : 0;
                    if (ms > 0) { try { if (cid != null) cm.setTorchMode(cid, true); } catch (Exception ignored) {} if (vib != null) vib.vibrate(VibrationEffect.createOneShot(ms, 200)); dtmf(800, 800); try { Thread.sleep(ms); } catch (Exception ignored) {} try { if (cid != null) cm.setTorchMode(cid, false); } catch (Exception ignored) {} try { Thread.sleep(140); } catch (Exception ignored) {} }
                    else try { Thread.sleep(ch == '/' ? 420 : 220); } catch (Exception ignored) {}
                }
                try { if (cid != null) cm.setTorchMode(cid, false); } catch (Exception ignored) {} run[0] = false; a.runOnUiThread(() -> tx.setText("⚡ Transmit"));
            }).start();
        });
        a.addExit(() -> run[0] = false); return null;
    }

    static View gallery(MainActivity a, LinearLayout body) {
        if (a.needPerm(Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_IMAGES" : "android.permission.READ_EXTERNAL_STORAGE", 50)) return null;
        Button pick = bt(a, "Open Photo Picker", ACC, BG); GridLayout g = new GridLayout(a); g.setColumnCount(3);
        LinearLayout c = addAll(crd(a), pick, g); body.addView(c);
        a.setRes((q, r, d) -> { if (q == 501 && r == -1 && d != null && d.getData() != null) showImg(a, d.getData(), "Photo"); });
        pick.setOnClickListener(v -> a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 501));
        try (Cursor cur = a.getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, new String[]{"_id","_display_name"}, null, null, "date_added DESC")) {
            int n = 0; while (cur != null && cur.moveToNext() && n++ < 36) {
                Uri u = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cur.getLong(0)); String nm = cur.getString(1);
                ImageView iv = new ImageView(a); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); iv.setBackgroundColor(CARD2);
                new Thread(() -> { Bitmap b = loadBmp(a, u, 240); if (b != null) a.runOnUiThread(() -> iv.setImageBitmap(b)); }).start();
                iv.setOnClickListener(v -> showImg(a, u, nm)); addGrid(a, g, iv, a.dp(104), 2);
            } if (n == 0) c.addView(tv(a, "No photos found.", 13, MUT, false));
        } catch (Exception e) { c.addView(tv(a, "Gallery err", 13, WARN, false)); } return null;
    }
    static void showImg(MainActivity a, Uri u, String title) {
        a.open("🖼 " + (title == null ? "Photo" : title), (act, body) -> {
            LinearLayout w = col(act, 6); w.setPadding(act.dp(6), act.dp(6), act.dp(6), act.dp(6));
            ImageView iv = new ImageView(act); iv.setScaleType(ImageView.ScaleType.FIT_CENTER); w.addView(iv, new LinearLayout.LayoutParams(-1, 0, 1f));
            Bitmap[] cur = {loadBmp(act, u, 1600)}; if (cur[0] != null) iv.setImageBitmap(cur[0]);
            Button rot = bt(act, "↻", CARD2, TXT), bw = bt(act, "B&W", CARD2, ACC), sep = bt(act, "Sepia", CARD2, WARN), inv = bt(act, "Inv", CARD2, TXT), sv = bt(act, "Save", OK, BG);
            rot.setOnClickListener(v -> { if (cur[0] == null) return; Matrix m = new Matrix(); m.postRotate(90); cur[0] = Bitmap.createBitmap(cur[0], 0, 0, cur[0].getWidth(), cur[0].getHeight(), m, true); iv.setImageBitmap(cur[0]); });
            bw.setOnClickListener(v -> { if (cur[0] != null) { cur[0] = toDocBw(cur[0]); iv.setImageBitmap(cur[0]); } });
            sep.setOnClickListener(v -> { if (cur[0] != null) { cur[0] = flt(cur[0], new float[]{.393f,.769f,.189f,0,0, .349f,.686f,.168f,0,0, .272f,.534f,.131f,0,0, 0,0,0,1,0}); iv.setImageBitmap(cur[0]); } });
            inv.setOnClickListener(v -> { if (cur[0] != null) { cur[0] = flt(cur[0], new float[]{-1,0,0,0,255, 0,-1,0,0,255, 0,0,-1,0,255, 0,0,0,1,0}); iv.setImageBitmap(cur[0]); } });
            sv.setOnClickListener(v -> { if (cur[0] == null) return; try { ByteArrayOutputStream bos = new ByteArrayOutputStream(); cur[0].compress(Bitmap.CompressFormat.PNG, 95, bos); String fn = "EDIT_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".png"; saveMedia(act, fn, "image/png", Environment.DIRECTORY_PICTURES + "/BirToolbox", MediaStore.Images.Media.EXTERNAL_CONTENT_URI, bos.toByteArray()); act.toast("Saved " + fn); } catch (Exception e) { act.toast("Err"); } });
            w.addView(rowWt(act, new View[]{rot, bw, sep, inv, sv}, 0.7f, 0.9f, 1, 0.8f, 1)); return w;
        });
    }
    private static Bitmap flt(Bitmap s, float[] m) { Bitmap o = Bitmap.createBitmap(s.getWidth(), s.getHeight(), Bitmap.Config.ARGB_8888); Paint p = new Paint(); p.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(m))); new Canvas(o).drawBitmap(s, 0, 0, p); return o; }

    static View music(MainActivity a, LinearLayout body) { return audioApp(a, body, false); }
    static View podcasts(MainActivity a, LinearLayout body) { return audioApp(a, body, true); }
    private static View audioApp(MainActivity a, LinearLayout body, boolean pod) {
        if (!pod && a.needPerm(Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_AUDIO" : "android.permission.READ_EXTERNAL_STORAGE", 51)) return null;
        TextView now = tv(a, pod ? "Open podcast / audiobook" : "Select a track", 14, ACC, true);
        MediaPlayer[] mp = {null}; float[] spd = {1f}; String[] key = {""};
        SeekBar seek = sld(a, 100, 0, p -> { if (mp[0] != null && Math.abs(p - mp[0].getCurrentPosition()) > 1500) mp[0].seekTo(p); });
        Button pp = bt(a, "▶ / ❚❚", ACC, BG), stop = bt(a, "■", ERR, TXT), pick = bt(a, "Pick File", CARD2, TXT);
        LinearLayout ctrl = addAll(crd(a), now, seek, rowWt(a, new View[]{pp, stop, pick}, 1.2f, 0.6f, 1));
        if (pod) {
            Button rw = bt(a, "−15s", CARD2, TXT), fw = bt(a, "+30s", CARD2, TXT), spB = bt(a, "1.0×", CARD2, ACC);
            rw.setOnClickListener(v -> { if (mp[0] != null) mp[0].seekTo(Math.max(0, mp[0].getCurrentPosition() - 15000)); });
            fw.setOnClickListener(v -> { if (mp[0] != null) mp[0].seekTo(Math.min(mp[0].getDuration(), mp[0].getCurrentPosition() + 30000)); });
            spB.setOnClickListener(v -> { float[] ss = {0.75f, 1f, 1.25f, 1.5f, 2f}; int ix = 1; for (int i = 0; i < ss.length; i++) if (Math.abs(ss[i] - spd[0]) < 0.05f) ix = (i + 1) % ss.length; spd[0] = ss[ix]; spB.setText(spd[0] + "×"); if (mp[0] != null) try { mp[0].setPlaybackParams(mp[0].getPlaybackParams().setSpeed(spd[0])); } catch (Exception ignored) {} });
            ctrl.addView(rowWt(a, new View[]{rw, fw, spB}));
        }
        body.addView(ctrl);
        ticker(a, 500, () -> { if (mp[0] != null) try { seek.setMax(Math.max(1, mp[0].getDuration())); seek.setProgress(mp[0].getCurrentPosition()); if (pod && !key[0].isEmpty()) a.sp("pod").edit().putInt(key[0], mp[0].getCurrentPosition()).apply(); } catch (Exception ignored) {} });
        java.util.function.BiConsumer<Uri, String> go = (u, lbl) -> {
            try { if (mp[0] != null) mp[0].release(); mp[0] = new MediaPlayer(); mp[0].setDataSource(a, u); mp[0].prepare(); key[0] = u.toString();
                if (pod) { int pos = a.sp("pod").getInt(key[0], 0); if (pos > 0 && pos < mp[0].getDuration()) mp[0].seekTo(pos); } mp[0].start(); now.setText("♪ " + lbl);
            } catch (Exception e) { now.setText("Play err"); }
        };
        pp.setOnClickListener(v -> { if (mp[0] != null) { if (mp[0].isPlaying()) mp[0].pause(); else mp[0].start(); } });
        stop.setOnClickListener(v -> { if (mp[0] != null) { try { mp[0].stop(); mp[0].release(); } catch (Exception ignored) {} mp[0] = null; now.setText("Stopped"); } });
        a.setRes((q, res, d) -> { if (q == 511 && res == -1 && d != null && d.getData() != null) go.accept(d.getData(), d.getData().getLastPathSegment()); });
        pick.setOnClickListener(v -> a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*"), 511));
        if (!pod) {
            LinearLayout list = crd(a);
            try (Cursor cur = a.getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, new String[]{"_id","title"}, null, null, "title ASC")) {
                int n = 0; while (cur != null && cur.moveToNext() && n++ < 50) { Uri u = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cur.getLong(0)); String t = cur.getString(1); TextView row = tv(a, "♪ " + t, 14, TXT, false); row.setPadding(0, a.dp(7), 0, a.dp(7)); row.setOnClickListener(v -> go.accept(u, t)); list.addView(row); }
            } catch (Exception ignored) {} body.addView(list);
        }
        a.addExit(() -> { if (mp[0] != null) { try { mp[0].release(); } catch (Exception ignored) {} mp[0] = null; } }); return null;
    }

    static View video(MainActivity a, LinearLayout body) {
        LinearLayout w = col(a, 8); w.setPadding(a.dp(8), a.dp(8), a.dp(8), a.dp(8));
        Button pick = bt(a, "Open Video File", ACC, BG); VideoView vv = new VideoView(a); MediaController mc = new MediaController(a); vv.setMediaController(mc); mc.setAnchorView(vv);
        w.addView(pick); w.addView(vv, new LinearLayout.LayoutParams(-1, 0, 1f));
        a.setRes((q, r, d) -> { if (q == 521 && r == -1 && d != null && d.getData() != null) { vv.setVideoURI(d.getData()); vv.start(); } });
        pick.setOnClickListener(v -> a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("video/*"), 521));
        a.addExit(vv::stopPlayback); return w;
    }

    static View recorder(MainActivity a, LinearLayout body) {
        if (a.needPerm("android.permission.RECORD_AUDIO", 40)) return null;
        File dir = new File(a.getFilesDir(), "recordings"); dir.mkdirs();
        Button rec = bt(a, "● Record", ERR, TXT); TextView st = mo(a, "Ready", 13, MUT); LinearLayout list = col(a, 6);
        body.addView(addAll(crd(a), rec, st, list)); MediaRecorder[] mr = {null}; MediaPlayer[] mp = {null}; Runnable[] ref = new Runnable[1];
        ref[0] = () -> {
            list.removeAllViews(); File[] fs = dir.listFiles(); if (fs == null || fs.length == 0) { list.addView(tv(a, "No recordings.", 13, MUT, false)); return; }
            Arrays.sort(fs, (x, y) -> Long.compare(y.lastModified(), x.lastModified()));
            for (File f : fs) {
                LinearLayout row = row(a, 6); row.addView(mo(a, f.getName() + " (" + (f.length() / 1024) + "K)", 12, TXT), wt(1));
                Button p = bt(a, "▶", ACC, BG), d = bt(a, "×", CARD2, ERR);
                p.setOnClickListener(v -> { try { if (mp[0] != null) mp[0].release(); mp[0] = new MediaPlayer(); mp[0].setDataSource(f.getAbsolutePath()); mp[0].prepare(); mp[0].start(); st.setText("Playing " + f.getName()); } catch (Exception ignored) {} });
                d.setOnClickListener(v -> { f.delete(); ref[0].run(); });
                row.addView(p, lp(a.dp(38), a.dp(34))); row.addView(d, lp(a.dp(38), a.dp(34))); list.addView(row);
            }
        };
        rec.setOnClickListener(v -> {
            if (mr[0] == null) try {
                String fn = "REC_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".m4a";
                MediaRecorder r = new MediaRecorder(); r.setAudioSource(1); r.setOutputFormat(2); r.setAudioEncoder(3); r.setAudioEncodingBitRate(96000); r.setAudioSamplingRate(44100);
                r.setOutputFile(new File(dir, fn).getAbsolutePath()); r.prepare(); r.start(); mr[0] = r; rec.setText("■ Stop"); st.setText("Recording " + fn);
            } catch (Exception e) { st.setText("Rec err"); }
            else { try { mr[0].stop(); mr[0].release(); } catch (Exception ignored) {} mr[0] = null; rec.setText("● Record"); st.setText("Saved"); ref[0].run(); }
        });
        ref[0].run(); a.addExit(() -> { try { if (mr[0] != null) { mr[0].stop(); mr[0].release(); } } catch (Exception ignored) {} try { if (mp[0] != null) mp[0].release(); } catch (Exception ignored) {} }); return null;
    }

    static View books(MainActivity a, LinearLayout body) {
        LinearLayout w = col(a, 6); w.setPadding(a.dp(6), a.dp(6), a.dp(6), a.dp(6));
        Button open = bt(a, "Open PDF/EPUB/TXT", ACC, BG), prev = bt(a, "◀", CARD2, TXT), next = bt(a, "▶", CARD2, TXT);
        TextView pgTv = mo(a, "0/0", 12, TXT); pgTv.setGravity(Gravity.CENTER);
        w.addView(rowWt(a, new View[]{open, prev, pgTv, next}, 1.6f, 0.6f, 0.8f, 0.6f));
        ScrollView sv = new ScrollView(a); ImageView iv = new ImageView(a); iv.setAdjustViewBounds(true); iv.setBackgroundColor(Color.WHITE);
        TextView txt = tv(a, "Open any .pdf, .epub, .txt or .md file offline.", 15, TXT, false);
        sv.addView(addAll(col(a, 4), iv, txt)); w.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        PdfRenderer[] ren = {null}; ParcelFileDescriptor[] pfd = {null}; List<String> chaps = new ArrayList<>(); int[] idx = {0};
        Runnable close = () -> { try { if (ren[0] != null) ren[0].close(); } catch (Exception ignored) {} try { if (pfd[0] != null) pfd[0].close(); } catch (Exception ignored) {} ren[0] = null; pfd[0] = null; chaps.clear(); };
        Runnable show = () -> {
            sv.scrollTo(0, 0);
            if (ren[0] != null) {
                iv.setVisibility(0); txt.setVisibility(8); PdfRenderer.Page pg = ren[0].openPage(idx[0]); int W = Math.max(800, a.getResources().getDisplayMetrics().widthPixels);
                Bitmap bmp = Bitmap.createBitmap(W, (int) ((float) W * pg.getHeight() / pg.getWidth()), Bitmap.Config.ARGB_8888);
                bmp.eraseColor(Color.WHITE); pg.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); pg.close();
                iv.setImageBitmap(bmp); pgTv.setText((idx[0] + 1) + "/" + ren[0].getPageCount());
            } else if (!chaps.isEmpty()) { iv.setVisibility(8); txt.setVisibility(0); txt.setText(chaps.get(idx[0])); pgTv.setText((idx[0] + 1) + "/" + chaps.size()); }
        };
        a.setRes((q, r, d) -> {
            if (q == 531 && r == -1 && d != null && d.getData() != null) {
                close.run(); Uri u = d.getData(); String nm = String.valueOf(u).toLowerCase(Locale.US), mime = a.getContentResolver().getType(u);
                try {
                    if ("application/pdf".equals(mime) || nm.endsWith(".pdf")) { pfd[0] = a.getContentResolver().openFileDescriptor(u, "r"); ren[0] = new PdfRenderer(pfd[0]); }
                    else if ("application/epub+zip".equals(mime) || nm.endsWith(".epub")) try (ZipInputStream zis = new ZipInputStream(a.getContentResolver().openInputStream(u))) {
                        ZipEntry e; while ((e = zis.getNextEntry()) != null) if (e.getName().toLowerCase(Locale.US).matches(".*\\.(xhtml|html|htm)$")) {
                            ByteArrayOutputStream bos = new ByteArrayOutputStream(); byte[] buf = new byte[4096]; int n; while ((n = zis.read(buf)) > 0) bos.write(buf, 0, n);
                            String s = Html.fromHtml(bos.toString("UTF-8"), Html.FROM_HTML_MODE_COMPACT).toString().trim(); if (!s.isEmpty()) chaps.add(s);
                        }
                    } else try (InputStream is = a.getContentResolver().openInputStream(u)) {
                        ByteArrayOutputStream bos = new ByteArrayOutputStream(); byte[] buf = new byte[4096]; int n; while ((n = is.read(buf)) > 0 && bos.size() < 300000) bos.write(buf, 0, n);
                        String all = bos.toString("UTF-8"); for (int i = 0; i < all.length(); i += 6000) chaps.add(all.substring(i, Math.min(all.length(), i + 6000)));
                    } idx[0] = 0; show.run();
                } catch (Exception e) { pgTv.setText("Err"); }
            }
        });
        open.setOnClickListener(v -> a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 531));
        prev.setOnClickListener(v -> { if (idx[0] > 0) { idx[0]--; show.run(); } });
        next.setOnClickListener(v -> { int mx = ren[0] != null ? ren[0].getPageCount() : chaps.size(); if (idx[0] < mx - 1) { idx[0]++; show.run(); } });
        a.addExit(close); return w;
    }

    static View paint(MainActivity a, LinearLayout body) {
        LinearLayout w = col(a, 6); w.setPadding(a.dp(6), a.dp(6), a.dp(6), a.dp(6));
        List<Path> ps = new ArrayList<>(); List<Integer> cs = new ArrayList<>(); List<Float> ws = new ArrayList<>();
        int[] cc = {Color.WHITE}; float[] cw = {10f};
        View cv = new View(a) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); Path cur;
            protected void onDraw(Canvas c) { c.drawColor(0xFF0F172A); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); for (int i = 0; i < ps.size(); i++) { p.setColor(cs.get(i)); p.setStrokeWidth(ws.get(i)); c.drawPath(ps.get(i), p); } }
            public boolean onTouchEvent(MotionEvent e) { if (e.getAction() == 0) { cur = new Path(); cur.moveTo(e.getX(), e.getY()); ps.add(cur); cs.add(cc[0]); ws.add(cw[0]); } else if (e.getAction() == 2 && cur != null) cur.lineTo(e.getX(), e.getY()); invalidate(); return true; }
        };
        w.addView(cv, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout pal = row(a, 5); int[] cols = {Color.WHITE, ACC, OK, WARN, ERR, 0xFF0F172A}; String[] lbs = {"W","B","G","Y","R","Eras"};
        for (int i = 0; i < cols.length; i++) { final int col = cols[i]; Button b = bt(a, lbs[i], col == Color.WHITE ? 0xFFE2E8F0 : col, col == Color.WHITE || col == WARN ? Color.BLACK : Color.WHITE); b.setOnClickListener(v -> { cc[0] = col; cw[0] = col == 0xFF0F172A ? 34f : 10f; }); pal.addView(b, wt(1)); }
        Button un = bt(a, "Undo", CARD2, TXT), cl = bt(a, "Clear", ERR, TXT), sv = bt(a, "Save PNG", ACC, BG);
        un.setOnClickListener(v -> { if (!ps.isEmpty()) { int i = ps.size() - 1; ps.remove(i); cs.remove(i); ws.remove(i); cv.invalidate(); } });
        cl.setOnClickListener(v -> { ps.clear(); cs.clear(); ws.clear(); cv.invalidate(); });
        sv.setOnClickListener(v -> { try { Bitmap b = Bitmap.createBitmap(cv.getWidth(), cv.getHeight(), Bitmap.Config.ARGB_8888); cv.draw(new Canvas(b)); ByteArrayOutputStream bos = new ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.PNG, 95, bos); String fn = "DRAW_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".png"; saveMedia(a, fn, "image/png", Environment.DIRECTORY_PICTURES + "/BirToolbox", MediaStore.Images.Media.EXTERNAL_CONTENT_URI, bos.toByteArray()); a.toast("Saved " + fn); } catch (Exception e) { a.toast("Err"); } });
        return addAll(w, pal, rowWt(a, new View[]{un, cl, sv}));
    }

    static View screenRec(MainActivity a, LinearLayout body) {
        Button btn = bt(a, "● Start Screen Recording", ERR, TXT); TextView st = mo(a, "Saves MP4 to Movies/BirToolbox", 12, MUT);
        body.addView(addAll(crd(a), btn, st));
        MediaProjectionManager mpm = (MediaProjectionManager) a.getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        MediaProjection[] mp = {null}; MediaRecorder[] mr = {null}; VirtualDisplay[] vd = {null}; File[] tmp = {null};
        Runnable stopRec = () -> {
            try { if (vd[0] != null) vd[0].release(); } catch (Exception ignored) {} vd[0] = null;
            try { if (mr[0] != null) { mr[0].stop(); mr[0].release(); } } catch (Exception ignored) {} mr[0] = null;
            try { if (mp[0] != null) mp[0].stop(); } catch (Exception ignored) {} mp[0] = null;
            a.stopService(new Intent(a, RecSvc.class));
            if (tmp[0] != null && tmp[0].exists()) {
                try { byte[] b = java.nio.file.Files.readAllBytes(tmp[0].toPath()); String fn = "SCR_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".mp4"; saveMedia(a, fn, "video/mp4", Environment.DIRECTORY_MOVIES + "/BirToolbox", MediaStore.Video.Media.EXTERNAL_CONTENT_URI, b); tmp[0].delete(); st.setText("Saved " + fn); a.toast("Saved " + fn); } catch (Exception e) { st.setText("Save err"); }
                tmp[0] = null;
            } btn.setText("● Start Screen Recording");
        };
        a.setRes((q, r, d) -> {
            if (q == 541 && r == -1 && d != null) {
                recReady = () -> {
                    try {
                        mp[0] = mpm.getMediaProjection(r, d); mp[0].registerCallback(new MediaProjection.Callback() { public void onStop() { a.runOnUiThread(stopRec); } }, new Handler(Looper.getMainLooper()));
                        DisplayMetrics dm = a.getResources().getDisplayMetrics(); int W = 720, H = Math.max(720, (720 * dm.heightPixels / Math.max(1, dm.widthPixels)) & ~1);
                        tmp[0] = new File(a.getCacheDir(), "scr.mp4"); MediaRecorder m = new MediaRecorder();
                        m.setVideoSource(2); m.setOutputFormat(2); m.setVideoEncoder(2); m.setVideoSize(W, H); m.setVideoFrameRate(30); m.setVideoEncodingBitRate(3500000);
                        m.setOutputFile(tmp[0].getAbsolutePath()); m.prepare(); m.start(); mr[0] = m;
                        vd[0] = mp[0].createVirtualDisplay("BT", W, H, dm.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, m.getSurface(), null, null);
                        btn.setText("■ Stop Screen Recording"); st.setText("Recording…");
                    } catch (Exception e) { st.setText("Rec err"); stopRec.run(); }
                }; a.startForegroundService(new Intent(a, RecSvc.class));
            }
        });
        btn.setOnClickListener(v -> { if (mp[0] == null) { if (Build.VERSION.SDK_INT >= 33) a.needPerm("android.permission.POST_NOTIFICATIONS", 542); a.startActivityForResult(mpm.createScreenCaptureIntent(), 541); } else stopRec.run(); });
        a.addExit(stopRec); return null;
    }

    static View sounds(MainActivity a, LinearLayout body) {
        boolean[] nRun = {false}, tRun = {false}, mRun = {false}; int[] nType = {0}, freq = {440}, bpm = {120};
        double[] brown = {0}, p0 = {0}, p1 = {0}, p2 = {0}, ph = {0}; Random rnd = new Random();
        LinearLayout nr = row(a, 6); String[] nms = {"White", "Pink", "Brown"};
        for (int i = 0; i < 3; i++) {
            final int tp = i; Button b = bt(a, nms[i], CARD2, TXT);
            b.setOnClickListener(v -> {
                if (nRun[0] && nType[0] == tp) { nRun[0] = false; a.toast("Off"); return; } nType[0] = tp;
                if (!nRun[0]) { nRun[0] = true; playPcm(1, nRun, (buf, sr) -> {
                    for (int k = 0; k < buf.length; k++) { double w = rnd.nextDouble()*2-1, val; if (nType[0]==0) val=w*0.25; else if (nType[0]==1) { p0[0]=0.997*p0[0]+w*0.029; p1[0]=0.985*p1[0]+w*0.032; p2[0]=0.950*p2[0]+w*0.048; val=(p0[0]+p1[0]+p2[0]+w*0.18)*0.28; } else { brown[0]=Math.max(-1,Math.min(1,brown[0]*0.99+w*0.06)); val=brown[0]*0.7; } buf[k]=(short)(val*24000); }
                }); } a.toast(nms[tp] + " noise on");
            }); nr.addView(b, wt(1));
        }
        Button nStop = bt(a, "Stop Noise", ERR, TXT); nStop.setOnClickListener(v -> nRun[0] = false);
        TextView hzTv = mo(a, "440 Hz", 18, TXT), bpmTv = mo(a, "120 BPM", 18, TXT);
        Button tb = bt(a, "Play Tone", ACC, BG), mb = bt(a, "Start Metronome", OK, BG);
        tb.setOnClickListener(v -> { tRun[0] = !tRun[0]; tb.setText(tRun[0] ? "Stop Tone" : "Play Tone"); if (tRun[0]) playPcm(1, tRun, (buf, sr) -> { double inc = 2*Math.PI*freq[0]/sr; for (int i = 0; i < buf.length; i++) { buf[i] = (short)(Math.sin(ph[0])*18000); ph[0] += inc; } }); });
        mb.setOnClickListener(v -> {
            mRun[0] = !mRun[0]; mb.setText(mRun[0] ? "Stop Metronome" : "Start Metronome");
            if (mRun[0]) new Thread(() -> {
                short[] clk = new short[1400]; for (int i = 0; i < clk.length; i++) clk[i] = (short)(Math.sin(i*0.18)*24000*(1-i/1400.0));
                AudioTrack at = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(1).build()).setAudioFormat(new AudioFormat.Builder().setSampleRate(44100).setEncoding(2).setChannelMask(4).build()).setBufferSizeInBytes(4096).build();
                at.play(); while (mRun[0]) { at.write(clk, 0, clk.length); try { Thread.sleep(Math.max(100, 60000 / bpm[0])); } catch (Exception ignored) {} }
                try { at.stop(); at.release(); } catch (Exception ignored) {}
            }).start();
        });
        addAll(body,
            addAll(crd(a), tv(a, "Background Noise (Sleep / Focus)", 15, ACC, true), nr, nStop),
            addAll(crd(a), tv(a, "Sine Tone Generator", 15, ACC, true), hzTv, sld(a, 2000, 440, p -> { freq[0] = Math.max(40, p); hzTv.setText(freq[0] + " Hz"); }), tb),
            addAll(crd(a), tv(a, "Metronome", 15, ACC, true), bpmTv, sld(a, 220, 120, p -> { bpm[0] = Math.max(30, p); bpmTv.setText(bpm[0] + " BPM"); }), mb));
        a.addExit(() -> { nRun[0] = false; tRun[0] = false; mRun[0] = false; }); return null;
    }

    static View notes(MainActivity a, LinearLayout body) {
        EditText ti = et(a, "Title"), et = et(a, "Note…"); et.setMinLines(4);
        Button sv = bt(a, "Save", ACC, BG), cp = bt(a, "Copy", CARD2, TXT), nw = bt(a, "New", CARD2, TXT);
        LinearLayout list = col(a, 6); addAll(body, addAll(crd(a), ti, et, rowWt(a, new View[]{sv, cp, nw}, 1, 1, 0.8f)), list);
        String[] ek = {null}; Runnable[] ren = new Runnable[1];
        ren[0] = () -> {
            list.removeAllViews(); Map<String, ?> all = a.sp("notes_v2").getAll(); if (all.isEmpty()) { list.addView(tv(a, "No notes.", 13, MUT, false)); return; }
            for (String k : all.keySet()) {
                String[] p = String.valueOf(all.get(k)).split("\n", 2); String t = p[0], b = p.length > 1 ? p[1] : "";
                Button ed = bt(a, "Open", CARD2, ACC), dl = bt(a, "Delete", CARD2, ERR);
                ed.setOnClickListener(v -> { ek[0] = k; ti.setText(t); et.setText(b); }); dl.setOnClickListener(v -> { a.sp("notes_v2").edit().remove(k).apply(); ren[0].run(); });
                list.addView(addAll(crd(a), tv(a, t.isEmpty() ? "Untitled" : t, 15, TXT, true), tv(a, b.length() > 90 ? b.substring(0, 90) + "…" : b, 12, MUT, false), rowWt(a, new View[]{ed, dl})));
            }
        };
        sv.setOnClickListener(v -> { String t = ti.getText().toString().trim(), b = et.getText().toString(); if (t.isEmpty() && b.trim().isEmpty()) return; a.sp("notes_v2").edit().putString(ek[0] != null ? ek[0] : String.valueOf(System.currentTimeMillis()), t + "\n" + b).apply(); ek[0] = null; ti.setText(""); et.setText(""); ren[0].run(); });
        cp.setOnClickListener(v -> copy(a, et.getText().toString())); nw.setOnClickListener(v -> { ek[0] = null; ti.setText(""); et.setText(""); }); ren[0].run(); return null;
    }

    static View reminders(MainActivity a, LinearLayout body) {
        LinearLayout ar = row(a, 6), list = col(a, 4); EditText et = et(a, "Task / Reminder"); Button add = bt(a, "+", ACC, BG);
        ar.addView(et, wt(1)); ar.addView(add, lp(a.dp(46), -2)); body.addView(addAll(crd(a), ar, list));
        Runnable[] ren = new Runnable[1];
        ren[0] = () -> {
            list.removeAllViews(); String raw = a.sp("todo").getString("items", ""); if (raw.isEmpty()) { list.addView(tv(a, "No tasks.", 13, MUT, false)); return; }
            String[] lines = raw.split("\n");
            for (int i = 0; i < lines.length; i++) {
                final int idx = i; boolean dn = lines[i].startsWith("1|"); String tx = lines[i].length() > 2 ? lines[i].substring(2) : lines[i];
                LinearLayout row = row(a, 6); CheckBox cb = new CheckBox(a); cb.setChecked(dn); cb.setText(tx); cb.setTextColor(dn ? MUT : TXT);
                cb.setOnCheckedChangeListener((b, ch) -> { lines[idx] = (ch ? "1|" : "0|") + tx; a.sp("todo").edit().putString("items", String.join("\n", lines)).apply(); ren[0].run(); });
                Button dl = bt(a, "×", CARD2, ERR); dl.setOnClickListener(v -> { StringBuilder sb = new StringBuilder(); for (int j = 0; j < lines.length; j++) if (j != idx) sb.append(lines[j]).append("\n"); a.sp("todo").edit().putString("items", sb.toString().trim()).apply(); ren[0].run(); });
                row.addView(cb, wt(1)); row.addView(dl, lp(a.dp(36), a.dp(34))); list.addView(row);
            }
        };
        add.setOnClickListener(v -> { String t = et.getText().toString().trim().replace("\n", " "); if (t.isEmpty()) return; String cur = a.sp("todo").getString("items", ""); a.sp("todo").edit().putString("items", (cur.isEmpty() ? "" : cur + "\n") + "0|" + t).apply(); et.setText(""); ren[0].run(); });
        ren[0].run(); return null;
    }

    static View journal(MainActivity a, LinearLayout body) {
        crud(a, body, "journal", new String[]{"Mood (😊 😐 😔 🔥 😴)", "Entry (" + new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date()) + ")"}, true, (p, c) -> addAll(c, tv(a, p[0].isEmpty() ? "📝" : p[0], 14, ACC, true), tv(a, p.length > 1 ? p[1] : "", 13, TXT, false)), null);
        return null;
    }

    static View calendar(MainActivity a, LinearLayout body) {
        CalendarView cv = new CalendarView(a); String[] key = {new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date())};
        TextView hdr = tv(a, "Events: " + key[0], 14, ACC, true); EditText ev = et(a, "Event / reminder…"); ev.setMinLines(3); ev.setText(a.sp("cal").getString(key[0], ""));
        Button sv = bt(a, "Save Date", ACC, BG);
        cv.setOnDateChangeListener((v, y, m, d) -> { key[0] = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d); hdr.setText("Events: " + key[0]); ev.setText(a.sp("cal").getString(key[0], "")); });
        sv.setOnClickListener(v -> { a.sp("cal").edit().putString(key[0], ev.getText().toString()).apply(); a.toast("Saved"); });
        body.addView(addAll(crd(a), cv, hdr, ev, sv)); return null;
    }

    static View files(MainActivity a, LinearLayout body) {
        File[] cur = {a.getExternalFilesDir(null) != null ? a.getExternalFilesDir(null) : a.getFilesDir()};
        TextView pTv = mo(a, "", 11, ACC); LinearLayout list = col(a, 4);
        Button up = bt(a, "↑", CARD2, TXT), app = bt(a, "App", CARD2, TXT), dl = bt(a, "Downl", CARD2, TXT), mk = bt(a, "+Dir", CARD2, ACC);
        body.addView(addAll(crd(a), pTv, rowWt(a, new View[]{up, app, dl, mk}, 0.6f, 1, 1, 1), list)); Runnable[] ren = new Runnable[1];
        ren[0] = () -> {
            pTv.setText(cur[0].getAbsolutePath()); list.removeAllViews(); File[] fs = cur[0].listFiles();
            if (fs == null) { list.addView(tv(a, "Empty / denied", 13, MUT, false)); return; }
            Arrays.sort(fs, (x, y) -> (x.isDirectory() == y.isDirectory()) ? x.getName().compareToIgnoreCase(y.getName()) : (x.isDirectory() ? -1 : 1));
            for (File f : fs) {
                LinearLayout row = row(a, 4); TextView tv = mo(a, (f.isDirectory() ? "📁 " : "📄 ") + f.getName() + (f.isDirectory() ? "" : " (" + (f.length() / 1024) + "K)"), 12, TXT);
                tv.setOnClickListener(v -> {
                    if (f.isDirectory()) { cur[0] = f; ren[0].run(); return; } String nm = f.getName().toLowerCase(Locale.US);
                    if (nm.matches(".*\\.(jpg|jpeg|png|webp)$")) showImg(a, Uri.fromFile(f), f.getName());
                    else if (nm.matches(".*\\.(txt|md|json|xml|csv|log)$")) a.open("📄 " + f.getName(), (act, b2) -> {
                        EditText ed = et(act, ""); ed.setMinLines(14); try { ed.setText(new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8)); } catch (Exception ignored) {}
                        Button sv = bt(act, "Save", ACC, BG); sv.setOnClickListener(x -> { try (FileOutputStream os = new FileOutputStream(f)) { os.write(ed.getText().toString().getBytes(StandardCharsets.UTF_8)); act.toast("Saved"); } catch (Exception e) { act.toast("Err"); } });
                        b2.addView(addAll(crd(act), sv, ed)); return null;
                    }); else a.toast(f.length() + " bytes");
                });
                row.addView(tv, wt(1));
                if (!f.isDirectory()) { Button zb = bt(a, f.getName().endsWith(".zip") ? "Unz" : "Zip", CARD2, ACC); zb.setOnClickListener(v -> { try { if (f.getName().endsWith(".zip")) unzip(f, cur[0]); else zipFile(f, new File(cur[0], f.getName() + ".zip")); ren[0].run(); } catch (Exception e) { a.toast("Err"); } }); row.addView(zb, lp(-2, a.dp(30))); }
                Button del = bt(a, "×", CARD2, ERR); del.setOnClickListener(v -> { f.delete(); ren[0].run(); }); row.addView(del, lp(a.dp(30), a.dp(30))); list.addView(row);
            }
        };
        mk.setOnClickListener(v -> { EditText nm = et(a, "Folder name"); new AlertDialog.Builder(a).setTitle("New Folder").setView(nm).setPositiveButton("Create", (d, w) -> { new File(cur[0], nm.getText().toString().trim()).mkdirs(); ren[0].run(); }).setNegativeButton("Cancel", null).show(); });
        up.setOnClickListener(v -> { if (cur[0].getParentFile() != null) { cur[0] = cur[0].getParentFile(); ren[0].run(); } });
        app.setOnClickListener(v -> { cur[0] = a.getFilesDir(); ren[0].run(); });
        dl.setOnClickListener(v -> { cur[0] = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS); ren[0].run(); });
        ren[0].run(); return null;
    }
    private static void zipFile(File s, File d) throws Exception { try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(d)); FileInputStream f = new FileInputStream(s)) { z.putNextEntry(new ZipEntry(s.getName())); byte[] b = new byte[4096]; int n; while ((n = f.read(b)) > 0) z.write(b, 0, n); } }
    private static void unzip(File zf, File out) throws Exception {
        String base = out.getCanonicalPath() + File.separator;
        try (ZipInputStream z = new ZipInputStream(new FileInputStream(zf))) {
            ZipEntry e; byte[] b = new byte[4096];
            while ((e = z.getNextEntry()) != null) { File f = new File(out, e.getName()); if (!f.getCanonicalPath().startsWith(base)) throw new SecurityException(); if (e.isDirectory()) f.mkdirs(); else { if (f.getParentFile() != null) f.getParentFile().mkdirs(); try (FileOutputStream fos = new FileOutputStream(f)) { int n; while ((n = z.read(b)) > 0) fos.write(b, 0, n); } } }
        }
    }

    static View passwords(MainActivity a, LinearLayout body) {
        SecureRandom sr = new SecureRandom(); TextView out = mo(a, "Tap Generate", 17, TXT), lenL = tv(a, "Length: 16", 12, MUT, false);
        SeekBar lb = sld(a, 40, 16, p -> lenL.setText("Length: " + Math.max(4, p))); CheckBox sym = new CheckBox(a); sym.setText("Symbols"); sym.setChecked(true); sym.setTextColor(TXT);
        Button gen = bt(a, "Generate", ACC, BG), cp = bt(a, "Copy", CARD2, TXT);
        gen.setOnClickListener(v -> { String pool = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789" + (sym.isChecked() ? "!@#$%^&*-_=+" : ""); StringBuilder sb = new StringBuilder(); for (int i = 0; i < Math.max(4, lb.getProgress()); i++) sb.append(pool.charAt(sr.nextInt(pool.length()))); out.setText(sb.toString()); });
        cp.setOnClickListener(v -> copy(a, out.getText().toString()));
        EditText mpw = et(a, "Master password"); mpw.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText sec = et(a, "Secrets…"); sec.setMinLines(3); Button lk = bt(a, "Encrypt", OK, BG), ul = bt(a, "Unlock", CARD2, TXT);
        lk.setOnClickListener(x -> { try { a.sp("vault").edit().putString("b", aes(sec.getText().toString(), mpw.getText().toString(), true)).apply(); sec.setText(""); a.toast("Encrypted"); } catch (Exception e) { a.toast("Err"); } });
        ul.setOnClickListener(x -> { try { String b = a.sp("vault").getString("b", ""); if (!b.isEmpty()) sec.setText(aes(b, mpw.getText().toString(), false)); } catch (Exception e) { a.toast("Wrong pw"); } });
        EditText b32 = et(a, "Base32 Secret"); b32.setText(a.sp("totp").getString("s", "JBSWY3DPEHPK3PXP")); TextView codeTv = mo(a, "000000", 28, OK);
        Button saveT = bt(a, "Save & Copy Code", CARD2, ACC);
        ticker(a, 1000, () -> { long sn = System.currentTimeMillis() / 1000L; try { codeTv.setText(totp(b32.getText().toString(), sn / 30L) + "  (" + (30 - sn % 30) + "s)"); } catch (Exception e) { codeTv.setText("Invalid Base32"); } });
        saveT.setOnClickListener(x -> { a.sp("totp").edit().putString("s", b32.getText().toString().trim()).apply(); copy(a, codeTv.getText().toString().split(" ")[0]); });
        addAll(body,
            addAll(crd(a), tv(a, "Password Generator", 15, ACC, true), out, lenL, lb, sym, rowWt(a, new View[]{gen, cp})),
            addAll(crd(a), tv(a, "AES-256-GCM Vault", 15, ACC, true), mpw, sec, rowWt(a, new View[]{lk, ul})),
            addAll(crd(a), tv(a, "2FA TOTP Authenticator (RFC 6238)", 15, ACC, true), b32, codeTv, saveT));
        return null;
    }
    private static String aes(String in, String pw, boolean enc) throws Exception {
        byte[] all = enc ? null : Base64.decode(in, Base64.NO_WRAP), salt = new byte[16], iv = new byte[12];
        if (enc) { SecureRandom sr = new SecureRandom(); sr.nextBytes(salt); sr.nextBytes(iv); } else { System.arraycopy(all, 0, salt, 0, 16); System.arraycopy(all, 16, iv, 0, 12); }
        SecretKeySpec key = new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(pw.toCharArray(), salt, 80_000, 256)).getEncoded(), "AES");
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(enc ? 1 : 2, key, new GCMParameterSpec(128, iv));
        if (enc) { byte[] ct = c.doFinal(in.getBytes(StandardCharsets.UTF_8)), o = new byte[28 + ct.length]; System.arraycopy(salt, 0, o, 0, 16); System.arraycopy(iv, 0, o, 16, 12); System.arraycopy(ct, 0, o, 28, ct.length); return Base64.encodeToString(o, Base64.NO_WRAP); }
        return new String(c.doFinal(all, 28, all.length - 28), StandardCharsets.UTF_8);
    }
    private static String totp(String b32, long step) throws Exception {
        String clean = b32.toUpperCase(Locale.US).replaceAll("[^A-Z2-7]", ""); ByteArrayOutputStream bos = new ByteArrayOutputStream(); int buf = 0, bits = 0;
        for (char c : clean.toCharArray()) { buf = (buf << 5) | "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".indexOf(c); bits += 5; if (bits >= 8) { bits -= 8; bos.write((buf >> bits) & 0xFF); } }
        byte[] msg = new byte[8]; for (int i = 7; i >= 0; i--) { msg[i] = (byte) (step & 0xFF); step >>= 8; }
        Mac mac = Mac.getInstance("HmacSHA1"); mac.init(new SecretKeySpec(bos.toByteArray(), "HmacSHA1")); byte[] h = mac.doFinal(msg); int off = h[h.length - 1] & 0xF;
        return String.format(Locale.US, "%06d", (((h[off] & 0x7F) << 24) | ((h[off + 1] & 0xFF) << 16) | ((h[off + 2] & 0xFF) << 8) | (h[off + 3] & 0xFF)) % 1_000_000);
    }

    private static final String[] LANGS = {"English","Türkçe","Español","Français","Deutsch","العربية","中文","日本語"};
    private static final String[][] PHR = {
        {"Hello","Merhaba","Hola","Bonjour","Hallo","مرحبا","你好","こんにちは"},{"Thank you","Teşekkürler","Gracias","Merci","Danke","شكرا","谢谢","ありがとう"},
        {"Yes / No","Evet / Hayır","Sí / No","Oui / Non","Ja / Nein","نعم / لا","是 / 不是","はい / いいえ"},{"Help!","Yardım!","¡Ayuda!","Au secours!","Hilfe!","النجدة!","救命!","助けて!"},
        {"Hospital","Hastane","Hospital","Hôpital","Krankenhaus","مستشفى","医院","病院"},{"Police","Polis","Policía","Police","Polizei","شرطة","警察","警察"},
        {"Water","Su","Agua","Eau","Wasser","ماء","水","水"},{"Food","Yemek","Comida","Nourriture","Essen","طعام","食物","食べ物"},
        {"How much?","Ne kadar?","¿Cuánto?","Combien?","Wie viel?","بكم؟","多少钱?","いくら?"},{"Where is…?","Nerede…?","¿Dónde…?","Où est…?","Wo ist…?","أين…؟","…在哪?","…はどこ?"},
        {"Airport","Havalimanı","Aeropuerto","Aéroport","Flughafen","مطار","机场","空港"},{"Hotel","Otel","Hotel","Hôtel","Hotel","فندق","酒店","ホテル"},
        {"Toilet","Tuvalet","Baño","Toilettes","Toilette","حمام","洗手间","トイレ"},{"1-5","Bir İki Üç Dört Beş","Uno Dos Tres Cuatro Cinco","Un Deux Trois Quatre Cinq","Eins Zwei Drei Vier Fünf","١ ٢ ٣ ٤ ٥","一 二 三 四 五","一 二 三 四 五"}
    };
    static View translate(MainActivity a, LinearLayout body) {
        LinearLayout box = col(a, 4); TextToSpeech[] tts = {new TextToSpeech(a, s -> {})};
        body.addView(addAll(crd(a), spin(a, LANGS, 1, pos -> {
            box.removeAllViews(); for (String[] row : PHR) { TextView tv = tv(a, row[0] + " → " + row[pos], 14, TXT, false); tv.setPadding(0, a.dp(4), 0, a.dp(4)); tv.setOnClickListener(x -> tts[0].speak(row[pos], 0, null, "tr")); box.addView(tv); }
        }), box));
        crud(a, body, "dict", new String[]{"Word / Phrase", "Translation"}, true, (p, card) -> card.addView(tv(a, p[0] + " → " + (p.length > 1 ? p[1] : ""), 14, TXT, true)), null);
        a.addExit(() -> { tts[0].stop(); tts[0].shutdown(); }); return null;
    }

    static View tts(MainActivity a, LinearLayout body) {
        EditText et = et(a, "Text to speak offline…"); et.setMinLines(4); TextView rl = tv(a, "Speed: 1.0×", 12, MUT, false);
        SeekBar rate = sld(a, 20, 10, p -> rl.setText(String.format(Locale.US, "Speed: %.1f×", Math.max(0.4f, p / 10f))));
        TextToSpeech[] t = {new TextToSpeech(a, s -> {})}; Button sp = bt(a, "🔊 Speak", ACC, BG), st = bt(a, "Stop", CARD2, TXT);
        sp.setOnClickListener(v -> { t[0].setSpeechRate(Math.max(0.4f, rate.getProgress() / 10f)); t[0].speak(et.getText().toString(), 0, null, "t"); });
        st.setOnClickListener(v -> t[0].stop());
        body.addView(addAll(crd(a), et, rl, rate, rowWt(a, new View[]{sp, st})));
        a.addExit(() -> { t[0].stop(); t[0].shutdown(); }); return null;
    }

    static View textTools(MainActivity a, LinearLayout body) {
        EditText in = et(a, "Input text…"); in.setMinLines(3); TextView stats = mo(a, "0 chars · 0 words", 11, MUT), out = mo(a, "", 13, TXT); out.setTextIsSelectable(true);
        in.addTextChangedListener(new SW(s -> stats.setText(s.length() + " chars · " + (s.trim().isEmpty() ? 0 : s.trim().split("\\s+").length) + " words · " + s.split("\n", -1).length + " lines")));
        String[] ops = {"UPPER","lower","Reverse","B64 Enc","B64 Dec","URL Enc","SHA-256","MD5"}; LinearLayout r1 = row(a, 5), r2 = row(a, 5);
        for (int i = 0; i < ops.length; i++) {
            final String op = ops[i]; Button b = bt(a, op, CARD2, TXT);
            b.setOnClickListener(v -> {
                String s = in.getText().toString();
                try {
                    switch (op) {
                        case "UPPER": out.setText(s.toUpperCase(Locale.US)); break; case "lower": out.setText(s.toLowerCase(Locale.US)); break;
                        case "Reverse": out.setText(new StringBuilder(s).reverse().toString()); break;
                        case "B64 Enc": out.setText(Base64.encodeToString(s.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP)); break;
                        case "B64 Dec": out.setText(new String(Base64.decode(s.trim(), Base64.DEFAULT), StandardCharsets.UTF_8)); break;
                        case "URL Enc": out.setText(URLEncoder.encode(s, "UTF-8")); break;
                        default: byte[] d = MessageDigest.getInstance(op).digest(s.getBytes(StandardCharsets.UTF_8)); StringBuilder sb = new StringBuilder(); for (byte x : d) sb.append(String.format("%02x", x)); out.setText(sb.toString());
                    }
                } catch (Exception e) { out.setText("Err"); }
            }); (i < 4 ? r1 : r2).addView(b, wt(1));
        }
        Button cp = bt(a, "Copy Output", ACC, BG); cp.setOnClickListener(v -> copy(a, out.getText().toString()));
        body.addView(addAll(crd(a), in, stats, r1, r2, out, cp)); return null;
    }
}
