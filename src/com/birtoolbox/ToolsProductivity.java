package com.birtoolbox;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

class ToolsProductivity {
    // 1. Offline Multi-Note Manager (create/edit/delete/search)
    static View notes(MainActivity a, LinearLayout body) {
        LinearLayout top = MainActivity.card(a);
        EditText titleEt = MainActivity.input(a, "Note title");
        EditText et = MainActivity.input(a, "Write offline note…");
        et.setMinLines(5);
        et.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        LinearLayout r = MainActivity.row(a, 6);
        Button save = MainActivity.btn(a, "Save Note", MainActivity.ACCENT, MainActivity.BG);
        Button copy = MainActivity.btn(a, "Copy", MainActivity.CARD2, MainActivity.TEXT);
        Button clear = MainActivity.btn(a, "New", MainActivity.CARD2, MainActivity.TEXT);
        r.addView(save, MainActivity.weight(1.2f));
        r.addView(copy, MainActivity.weight(1));
        r.addView(clear, MainActivity.weight(0.8f));
        top.addView(titleEt); top.addView(et); top.addView(r);
        body.addView(top);

        LinearLayout list = MainActivity.col(a, 6);
        body.addView(list);

        final String[] editKey = {null};
        final Runnable[] render = new Runnable[1];
        render[0] = () -> {
            list.removeAllViews();
            java.util.Map<String, ?> all = a.prefs("notes_v2").getAll();
            if (all.isEmpty()) { list.addView(MainActivity.tv(a, "No saved notes yet.", 13, MainActivity.MUTED, false)); return; }
            for (String k : all.keySet()) {
                String val = String.valueOf(all.get(k));
                String[] parts = val.split("\n", 2);
                String t = parts[0], b = parts.length > 1 ? parts[1] : "";
                LinearLayout card = MainActivity.card(a);
                card.addView(MainActivity.tv(a, t.isEmpty() ? "Untitled" : t, 15, MainActivity.TEXT, true));
                card.addView(MainActivity.tv(a, b.length() > 100 ? b.substring(0, 100) + "…" : b, 13, MainActivity.MUTED, false));
                LinearLayout br = MainActivity.row(a, 6);
                Button ed = MainActivity.btn(a, "Open", MainActivity.CARD2, MainActivity.ACCENT);
                Button del = MainActivity.btn(a, "Delete", MainActivity.CARD2, MainActivity.DANGER);
                ed.setOnClickListener(v -> { editKey[0] = k; titleEt.setText(t); et.setText(b); });
                del.setOnClickListener(v -> { a.prefs("notes_v2").edit().remove(k).apply(); render[0].run(); });
                br.addView(ed, MainActivity.weight(1)); br.addView(del, MainActivity.weight(1));
                card.addView(br);
                list.addView(card);
            }
        };
        save.setOnClickListener(v -> {
            String t = titleEt.getText().toString().trim();
            String b = et.getText().toString();
            if (t.isEmpty() && b.trim().isEmpty()) return;
            String k = editKey[0] != null ? editKey[0] : String.valueOf(System.currentTimeMillis());
            a.prefs("notes_v2").edit().putString(k, t + "\n" + b).apply();
            editKey[0] = null; titleEt.setText(""); et.setText("");
            a.toast("Saved"); render[0].run();
        });
        copy.setOnClickListener(v -> copyText(a, et.getText().toString()));
        clear.setOnClickListener(v -> { editKey[0] = null; titleEt.setText(""); et.setText(""); });
        render[0].run();
        return null;
    }

    // 2. Offline Checklist / Todo
    static View checklist(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        LinearLayout addRow = MainActivity.row(a, 6);
        EditText et = MainActivity.input(a, "New task…");
        Button add = MainActivity.btn(a, "+", MainActivity.ACCENT, MainActivity.BG);
        addRow.addView(et, MainActivity.weight(1));
        addRow.addView(add, MainActivity.lp(a.dp(48), -2));
        c.addView(addRow);
        LinearLayout list = MainActivity.col(a, 4);
        c.addView(list);
        body.addView(c);

        final Runnable[] render = new Runnable[1];
        render[0] = () -> {
            list.removeAllViews();
            String raw = a.prefs("todo").getString("items", "");
            if (raw.isEmpty()) { list.addView(MainActivity.tv(a, "No tasks yet.", 13, MainActivity.MUTED, false)); return; }
            String[] lines = raw.split("\n");
            for (int i = 0; i < lines.length; i++) {
                final int idx = i;
                String ln = lines[i];
                boolean done = ln.startsWith("1|");
                String txt = ln.length() > 2 ? ln.substring(2) : ln;
                LinearLayout row = MainActivity.row(a, 6);
                CheckBox cb = new CheckBox(a);
                cb.setChecked(done);
                cb.setText(txt);
                cb.setTextColor(done ? MainActivity.MUTED : MainActivity.TEXT);
                cb.setOnCheckedChangeListener((b, ch) -> {
                    lines[idx] = (ch ? "1|" : "0|") + txt;
                    a.prefs("todo").edit().putString("items", String.join("\n", lines)).apply();
                    render[0].run();
                });
                Button del = MainActivity.btn(a, "×", MainActivity.CARD2, MainActivity.DANGER);
                del.setOnClickListener(v -> {
                    StringBuilder sb = new StringBuilder();
                    for (int j = 0; j < lines.length; j++) if (j != idx) sb.append(lines[j]).append("\n");
                    a.prefs("todo").edit().putString("items", sb.toString().trim()).apply();
                    render[0].run();
                });
                row.addView(cb, MainActivity.weight(1));
                row.addView(del, MainActivity.lp(a.dp(38), a.dp(36)));
                list.addView(row);
            }
        };
        add.setOnClickListener(v -> {
            String t = et.getText().toString().trim().replace("\n", " ");
            if (t.isEmpty()) return;
            String cur = a.prefs("todo").getString("items", "");
            a.prefs("todo").edit().putString("items", (cur.isEmpty() ? "" : cur + "\n") + "0|" + t).apply();
            et.setText("");
            render[0].run();
        });
        render[0].run();
        return null;
    }

    // 3. Password Generator & AES-GCM Offline Vault
    static View passwords(MainActivity a, LinearLayout body) {
        SecureRandom sr = new SecureRandom();
        LinearLayout c = MainActivity.card(a);
        c.addView(MainActivity.tv(a, "Password Generator", 16, MainActivity.ACCENT, true));
        TextView out = MainActivity.mono(a, "Tap Generate", 18, MainActivity.TEXT);
        SeekBar lenBar = new SeekBar(a);
        lenBar.setMax(40); lenBar.setProgress(16);
        TextView lenLbl = MainActivity.tv(a, "Length: 16", 13, MainActivity.MUTED, false);
        lenBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { lenLbl.setText("Length: " + Math.max(4, p)); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        CheckBox sym = new CheckBox(a); sym.setText("Symbols (!@#…)"); sym.setChecked(true); sym.setTextColor(MainActivity.TEXT);
        LinearLayout r = MainActivity.row(a, 8);
        Button gen = MainActivity.btn(a, "Generate", MainActivity.ACCENT, MainActivity.BG);
        Button cp = MainActivity.btn(a, "Copy", MainActivity.CARD2, MainActivity.TEXT);
        gen.setOnClickListener(v -> {
            String pool = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789" + (sym.isChecked() ? "!@#$%^&*()-_=+?" : "");
            int n = Math.max(4, lenBar.getProgress());
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) sb.append(pool.charAt(sr.nextInt(pool.length())));
            out.setText(sb.toString());
        });
        cp.setOnClickListener(v -> copyText(a, out.getText().toString()));
        r.addView(gen, MainActivity.weight(1)); r.addView(cp, MainActivity.weight(1));
        c.addView(out); c.addView(lenLbl); c.addView(lenBar); c.addView(sym); c.addView(r);
        body.addView(c);

        // AES-256-GCM Vault
        LinearLayout v = MainActivity.card(a);
        v.addView(MainActivity.tv(a, "Encrypted Vault (AES-256-GCM)", 16, MainActivity.ACCENT, true));
        EditText master = MainActivity.input(a, "Master password");
        master.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText data = MainActivity.input(a, "Decrypted secret text…");
        data.setMinLines(4);
        LinearLayout vr = MainActivity.row(a, 8);
        Button lock = MainActivity.btn(a, "Encrypt & Save", MainActivity.ACCENT2, MainActivity.BG);
        Button unlock = MainActivity.btn(a, "Unlock", MainActivity.CARD2, MainActivity.TEXT);
        lock.setOnClickListener(btn -> {
            try {
                String enc = encrypt(data.getText().toString(), master.getText().toString());
                a.prefs("vault").edit().putString("blob", enc).apply();
                data.setText("");
                a.toast("Encrypted & saved");
            } catch (Exception e) { a.toast("Encrypt error"); }
        });
        unlock.setOnClickListener(btn -> {
            try {
                String blob = a.prefs("vault").getString("blob", "");
                if (blob.isEmpty()) { a.toast("Vault empty"); return; }
                data.setText(decrypt(blob, master.getText().toString()));
            } catch (Exception e) { a.toast("Wrong password or corrupt"); }
        });
        vr.addView(lock, MainActivity.weight(1)); vr.addView(unlock, MainActivity.weight(1));
        v.addView(master); v.addView(data); v.addView(vr);
        body.addView(v);
        return null;
    }

    private static SecretKeySpec derive(String pw, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(pw.toCharArray(), salt, 100_000, 256);
        return new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(), "AES");
    }

    private static String encrypt(String plain, String pw) throws Exception {
        byte[] salt = new byte[16], iv = new byte[12];
        SecureRandom sr = new SecureRandom(); sr.nextBytes(salt); sr.nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, derive(pw, salt), new GCMParameterSpec(128, iv));
        byte[] ct = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        byte[] out = new byte[28 + ct.length];
        System.arraycopy(salt, 0, out, 0, 16);
        System.arraycopy(iv, 0, out, 16, 12);
        System.arraycopy(ct, 0, out, 28, ct.length);
        return Base64.encodeToString(out, Base64.NO_WRAP);
    }

    private static String decrypt(String b64, String pw) throws Exception {
        byte[] all = Base64.decode(b64, Base64.NO_WRAP);
        byte[] salt = new byte[16], iv = new byte[12], ct = new byte[all.length - 28];
        System.arraycopy(all, 0, salt, 0, 16);
        System.arraycopy(all, 16, iv, 0, 12);
        System.arraycopy(all, 28, ct, 0, ct.length);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, derive(pw, salt), new GCMParameterSpec(128, iv));
        return new String(c.doFinal(ct), StandardCharsets.UTF_8);
    }

    // 4. Text Tools (case, count, Base64, Hash)
    static View textTools(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        EditText in = MainActivity.input(a, "Input text…");
        in.setMinLines(4);
        TextView out = MainActivity.mono(a, "", 13, MainActivity.TEXT);
        out.setTextIsSelectable(true);
        c.addView(in);

        String[] ops = {"UPPER", "lower", "B64 Enc", "B64 Dec", "SHA-256", "MD5"};
        LinearLayout r1 = MainActivity.row(a, 6), r2 = MainActivity.row(a, 6);
        for (int i = 0; i < ops.length; i++) {
            final String op = ops[i];
            Button b = MainActivity.btn(a, op, MainActivity.CARD2, MainActivity.TEXT);
            b.setOnClickListener(v -> {
                String s = in.getText().toString();
                try {
                    switch (op) {
                        case "UPPER": out.setText(s.toUpperCase(Locale.US)); break;
                        case "lower": out.setText(s.toLowerCase(Locale.US)); break;
                        case "B64 Enc": out.setText(Base64.encodeToString(s.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP)); break;
                        case "B64 Dec": out.setText(new String(Base64.decode(s.trim(), Base64.DEFAULT), StandardCharsets.UTF_8)); break;
                        case "SHA-256": out.setText(hash(s, "SHA-256")); break;
                        case "MD5": out.setText(hash(s, "MD5")); break;
                    }
                } catch (Exception e) { out.setText("Error: " + e.getMessage()); }
            });
            (i < 3 ? r1 : r2).addView(b, MainActivity.weight(1));
        }
        c.addView(r1); c.addView(r2); c.addView(out);
        Button cp = MainActivity.btn(a, "Copy Output", MainActivity.ACCENT, MainActivity.BG);
        cp.setOnClickListener(v -> copyText(a, out.getText().toString()));
        c.addView(cp);
        body.addView(c);
        return null;
    }

    private static String hash(String s, String alg) throws Exception {
        byte[] d = MessageDigest.getInstance(alg).digest(s.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : d) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    static void copyText(MainActivity a, String s) {
        ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("birtoolbox", s));
        a.toast("Copied");
    }
}
