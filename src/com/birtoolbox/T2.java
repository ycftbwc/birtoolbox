package com.birtoolbox;

import static com.birtoolbox.MainActivity.*;
import android.app.*;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.bluetooth.le.ScanResult;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.hardware.*;
import android.hardware.camera2.*;
import android.location.*;
import android.media.*;
import android.net.*;
import android.net.wifi.*;
import android.nfc.*;
import android.os.*;
import android.provider.Settings;
import android.util.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.*;
import java.util.*;

class T2 {
    private static final DecimalFormat DF = new DecimalFormat("0.########");

    static View worldClock(MainActivity a, LinearLayout body) {
        String[] zs = {"UTC","Europe/Istanbul","Europe/London","Europe/Berlin","America/New_York","America/Los_Angeles","Asia/Tokyo","Asia/Dubai","Australia/Sydney"};
        LinearLayout c = crd(a); TextView loc = mo(a, "", 24, ACC); loc.setGravity(Gravity.CENTER); c.addView(loc);
        TextView[] r = new TextView[zs.length]; for (int i = 0; i < zs.length; i++) { r[i] = mo(a, "", 14, TXT); c.addView(r[i]); }
        body.addView(c); SimpleDateFormat lf = new SimpleDateFormat("HH:mm:ss  EEE dd MMM", Locale.US);
        ticker(a, 1000, () -> {
            Date d = new Date(); loc.setText(lf.format(d));
            for (int i = 0; i < zs.length; i++) { SimpleDateFormat f = new SimpleDateFormat("HH:mm:ss (z)", Locale.US); f.setTimeZone(TimeZone.getTimeZone(zs[i])); r[i].setText(String.format(Locale.US, "%-13s %s", (zs[i].contains("/") ? zs[i].split("/")[1].replace("_", " ") : zs[i]), f.format(d))); }
        }); return null;
    }

    static View alarms(MainActivity a, LinearLayout body) {
        TimePicker tp = new TimePicker(a); tp.setIs24HourView(true); EditText lbl = et(a, "Alarm label");
        Button set = bt(a, "Set Alarm", ACC, BG), can = bt(a, "Cancel", ERR, TXT);
        TextView st = mo(a, a.sp("alarm").getString("last", "No alarm"), 13, MUT);
        set.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33) a.needPerm("android.permission.POST_NOTIFICATIONS", 10);
            Calendar cal = Calendar.getInstance(); cal.set(Calendar.HOUR_OF_DAY, tp.getHour()); cal.set(Calendar.MINUTE, tp.getMinute()); cal.set(Calendar.SECOND, 0);
            if (cal.getTimeInMillis() <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1);
            String m = lbl.getText().toString().trim(); if (m.isEmpty()) m = "Alarm";
            PendingIntent pi = PendingIntent.getBroadcast(a, 101, new Intent(a, AlarmRx.class).putExtra("msg", m), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am = (AlarmManager) a.getSystemService(Context.ALARM_SERVICE); if (am != null) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
            String s = String.format(Locale.US, "Set %02d:%02d — %s", tp.getHour(), tp.getMinute(), m); a.sp("alarm").edit().putString("last", s).apply(); st.setText(s); a.toast("Alarm set");
        });
        can.setOnClickListener(v -> {
            AlarmManager am = (AlarmManager) a.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(PendingIntent.getBroadcast(a, 101, new Intent(a, AlarmRx.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            a.sp("alarm").edit().putString("last", "No alarm").apply(); st.setText("No alarm");
        });
        body.addView(addAll(crd(a), tp, lbl, set, can, st)); return null;
    }

    static View stopwatch(MainActivity a, LinearLayout body) {
        TextView disp = mo(a, "00:00.00", 40, ACC), laps = mo(a, "", 13, MUT); disp.setGravity(Gravity.CENTER);
        Button st = bt(a, "Start", OK, BG), lp = bt(a, "Lap", CARD2, TXT), rs = bt(a, "Reset", ERR, TXT);
        body.addView(addAll(crd(a), disp, rowWt(a, new View[]{st, lp, rs}), laps));
        boolean[] run = {false}; long[] base = {0}, el = {0}; int[] ln = {0};
        ticker(a, 33, () -> { if (run[0]) { long ms = el[0] + SystemClock.elapsedRealtime() - base[0]; disp.setText(String.format(Locale.US, "%02d:%02d.%02d", ms / 60000, (ms / 1000) % 60, (ms % 1000) / 10)); } });
        st.setOnClickListener(v -> { if (!run[0]) { run[0] = true; base[0] = SystemClock.elapsedRealtime(); st.setText("Pause"); } else { run[0] = false; el[0] += SystemClock.elapsedRealtime() - base[0]; st.setText("Resume"); } });
        lp.setOnClickListener(v -> { long ms = run[0] ? el[0] + SystemClock.elapsedRealtime() - base[0] : el[0]; laps.setText("#" + (++ln[0]) + " " + String.format(Locale.US, "%02d:%02d.%02d", ms / 60000, (ms / 1000) % 60, (ms % 1000) / 10) + "\n" + laps.getText()); });
        rs.setOnClickListener(v -> { run[0] = false; el[0] = 0; ln[0] = 0; disp.setText("00:00.00"); laps.setText(""); st.setText("Start"); });
        return null;
    }

    static View timer(MainActivity a, LinearLayout body) {
        TextView disp = mo(a, "05:00", 44, ACC); disp.setGravity(Gravity.CENTER);
        LinearLayout pr = row(a, 6); long[] rem = {300_000}, end = {0}; boolean[] run = {false};
        for (int m : new int[]{1, 5, 15, 25}) { Button b = bt(a, m + "m", CARD2, TXT); b.setOnClickListener(v -> { run[0] = false; rem[0] = m * 60_000L; disp.setText(String.format(Locale.US, "%02d:00", m)); }); pr.addView(b, wt(1)); }
        EditText cus = num(a, "Custom seconds"); Button st = bt(a, "Start", OK, BG), sp = bt(a, "Stop", ERR, TXT);
        body.addView(addAll(crd(a), disp, pr, cus, rowWt(a, new View[]{st, sp})));
        ticker(a, 200, () -> {
            if (!run[0]) return; long lf = end[0] - SystemClock.elapsedRealtime();
            if (lf <= 0) { run[0] = false; rem[0] = 0; disp.setText("00:00"); a.toast("Timer done!"); Vibrator v = (Vibrator) a.getSystemService(Context.VIBRATOR_SERVICE); if (v != null) v.vibrate(VibrationEffect.createOneShot(900, 255)); return; }
            rem[0] = lf; long s = (lf + 999) / 1000; disp.setText(String.format(Locale.US, "%02d:%02d", s / 60, s % 60));
        });
        st.setOnClickListener(v -> { String cs = cus.getText().toString().trim(); if (!cs.isEmpty() && !run[0]) try { rem[0] = Long.parseLong(cs) * 1000L; cus.setText(""); } catch (Exception ignored) {} if (rem[0] > 0) { run[0] = true; end[0] = SystemClock.elapsedRealtime() + rem[0]; } });
        sp.setOnClickListener(v -> run[0] = false); return null;
    }

    static View calculator(MainActivity a, LinearLayout body) {
        StringBuilder expr = new StringBuilder();
        TextView hi = mo(a, a.sp("calc").getString("h", ""), 11, MUT), ex = mo(a, "0", 18, MUT), rs = mo(a, "", 28, TXT);
        ex.setGravity(Gravity.END); rs.setGravity(Gravity.END);
        String[] ks = {"sin(","cos(","tan(","√(","ln(","(",")","^","π","e","C","⌫","%","÷","×","7","8","9","-","log(","4","5","6","+","!","1","2","3",".","="};
        GridLayout g = new GridLayout(a); g.setColumnCount(5);
        for (String k : ks) {
            Button b = bt(a, k, k.equals("=") ? ACC : k.equals("C") ? ERR : "+-×÷^%!".contains(k) ? 0xFF1E3A5F : CARD2, k.equals("=") ? BG : TXT);
            b.setTextSize(15); b.setOnClickListener(v -> {
                if (k.equals("C")) { expr.setLength(0); rs.setText(""); }
                else if (k.equals("⌫")) { if (expr.length() > 0) expr.deleteCharAt(expr.length() - 1); }
                else if (k.equals("=")) { try { String o = DF.format(eval(expr.toString())), h = expr + " = " + o; hi.setText(h); a.sp("calc").edit().putString("h", h).apply(); expr.setLength(0); expr.append(o); } catch (Exception e) { rs.setText("Error"); return; } }
                else expr.append(k);
                String s = expr.toString(); ex.setText(s.isEmpty() ? "0" : s); try { rs.setText(s.isEmpty() ? "" : DF.format(eval(s))); } catch (Exception e) { rs.setText(""); }
            }); addGrid(a, g, b, a.dp(50), 2);
        }
        addAll(body, addAll(crd(a), hi, ex, rs), g); return null;
    }
    static double eval(String raw) {
        String s = raw.replace("×","*").replace("÷","/").replace("√","sqrt").replace("π",String.valueOf(Math.PI)).replace(" ","").replaceAll("(?<![a-zA-Z])e(?![a-zA-Z])",String.valueOf(Math.E));
        return new Object() {
            int p = -1, ch; void nx() { ch = (++p < s.length()) ? s.charAt(p) : -1; }
            boolean eat(int c) { if (ch == c) { nx(); return true; } return false; }
            double parse() { nx(); double x = expr(); if (p < s.length()) throw new RuntimeException(); return x; }
            double expr() { double x = term(); for (;;) { if (eat('+')) x += term(); else if (eat('-')) x -= term(); else return x; } }
            double term() { double x = fac(); for (;;) { if (eat('*')) x *= fac(); else if (eat('/')) x /= fac(); else if (eat('%')) x %= fac(); else return x; } }
            double fac() {
                if (eat('+')) return fac(); if (eat('-')) return -fac(); double x; int st = p;
                if (eat('(')) { x = expr(); eat(')'); }
                else if ((ch >= '0' && ch <= '9') || ch == '.') { while ((ch >= '0' && ch <= '9') || ch == '.') nx(); x = Double.parseDouble(s.substring(st, p)); }
                else if (ch >= 'a' && ch <= 'z') {
                    while (ch >= 'a' && ch <= 'z') nx(); String fn = s.substring(st, p); x = fac();
                    switch (fn) { case "sqrt": x = Math.sqrt(x); break; case "sin": x = Math.sin(Math.toRadians(x)); break; case "cos": x = Math.cos(Math.toRadians(x)); break; case "tan": x = Math.tan(Math.toRadians(x)); break; case "ln": x = Math.log(x); break; case "log": x = Math.log10(x); break; default: throw new RuntimeException(); }
                } else throw new RuntimeException();
                if (eat('!')) { double f = 1; for (int i = 2; i <= (int) x && i <= 170; i++) f *= i; x = f; }
                if (eat('^')) x = Math.pow(x, fac()); return x;
            }
        }.parse();
    }

    private static final String[] U_CAT = {"Length","Weight","Temp","Speed","Volume","Data","Time","Area","Pressure"};
    private static final String[][] U_NM = {{"m","km","cm","mm","mi","yd","ft","in"},{"kg","g","mg","lb","oz","t"},{"°C","°F","K"},{"m/s","km/h","mph","kn"},{"L","mL","m³","gal","qt","cup"},{"B","KB","MB","GB","TB","bit"},{"s","min","h","d","wk","yr"},{"m²","km²","cm²","ha","ac","ft²"},{"Pa","kPa","hPa","bar","psi","atm"}};
    private static final double[][] U_FC = {{1,1000,.01,.001,1609.344,.9144,.3048,.0254},{1,.001,1e-6,.45359237,.02834952,1000},{1,1,1},{1,1/3.6,.44704,.514444},{1,.001,1000,3.7854118,.946353,.236588},{1,1024,1048576,1073741824.0,1099511627776.0,.125},{1,60,3600,86400,604800,31557600},{1,1e6,1e-4,10000,4046.856,.092903},{1,1000,100,1e5,6894.757,101325}};
    static View units(MainActivity a, LinearLayout body) {
        int[] sel = {0, 0}; EditText ve = num(a, "Value"); ve.setText("1"); TextView out = mo(a, "", 14, TXT); Spinner[] fsRef = {null};
        Runnable calc = () -> {
            int ci = sel[0], fi = sel[1]; double v = parseD(ve, 0); StringBuilder sb = new StringBuilder();
            for (int i = 0; i < U_NM[ci].length; i++) {
                double r = ci == 2 ? (i == 0 ? (fi == 0 ? v : fi == 1 ? (v - 32) * 5 / 9 : v - 273.15) : i == 1 ? ((fi == 0 ? v : fi == 1 ? (v - 32) * 5 / 9 : v - 273.15) * 9 / 5 + 32) : (fi == 0 ? v + 273.15 : fi == 1 ? (v - 32) * 5 / 9 + 273.15 : v)) : v * U_FC[ci][fi] / U_FC[ci][i];
                sb.append(String.format(Locale.US, "%-6s %s\n", U_NM[ci][i], DF.format(r)));
            } out.setText(sb.toString());
        };
        Spinner cs = spin(a, U_CAT, 0, pos -> { sel[0] = pos; sel[1] = 0; if (fsRef[0] != null) fsRef[0].setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, U_NM[pos])); calc.run(); });
        fsRef[0] = spin(a, U_NM[0], 0, pos -> { sel[1] = pos; calc.run(); }); ve.addTextChangedListener(new SW(s -> calc.run()));
        body.addView(addAll(crd(a), cs, ve, fsRef[0], out)); calc.run(); return null;
    }

    static View currency(MainActivity a, LinearLayout body) {
        String[] cur = {"USD","EUR","TRY","GBP","JPY","CHF","CAD","AUD","CNY","GOLD/g"};
        double[] def = {1, 0.92, 35.5, 0.79, 154.0, 0.88, 1.40, 1.54, 7.25, 0.0118}, rt = new double[cur.length];
        for (int i = 0; i < cur.length; i++) rt[i] = Double.parseDouble(a.sp("fx").getString(cur[i], String.valueOf(def[i])));
        EditText amt = num(a, "Amount"); amt.setText("100"); TextView out = mo(a, "", 14, TXT); int[] sel = {0};
        Runnable calc = () -> { double usd = parseD(amt, 0) / Math.max(1e-9, rt[sel[0]]); StringBuilder sb = new StringBuilder(); for (int i = 0; i < cur.length; i++) sb.append(String.format(Locale.US, "%-7s %,.2f\n", cur[i], usd * rt[i])); out.setText(sb.toString()); };
        Spinner sp = spin(a, cur, 0, pos -> { sel[0] = pos; calc.run(); }); amt.addTextChangedListener(new SW(s -> calc.run()));
        Button ed = bt(a, "Edit Rate (vs 1 USD)", CARD2, ACC);
        ed.setOnClickListener(v -> { int i = sel[0]; EditText re = num(a, "1 USD in " + cur[i]); re.setText(String.valueOf(rt[i])); new AlertDialog.Builder(a).setTitle("Set " + cur[i] + " Rate").setView(re).setPositiveButton("Save", (d, w) -> { rt[i] = Math.max(1e-6, parseD(re, rt[i])); a.sp("fx").edit().putString(cur[i], String.valueOf(rt[i])).apply(); calc.run(); }).setNegativeButton("Cancel", null).show(); });
        body.addView(addAll(crd(a), amt, sp, out, ed)); calc.run(); return null;
    }

    static View finance(MainActivity a, LinearLayout body) {
        calcCard(a, body, "Tip & Split", new String[]{"Bill","Tip %","People"}, e -> { double b = parseD(e[0], 0), t = b * parseD(e[1], 0) / 100, p = Math.max(1, parseD(e[2], 1)); return String.format(Locale.US, "Tip: %.2f | Total: %.2f | Each: %.2f", t, b + t, (b + t) / p); });
        calcCard(a, body, "Discount", new String[]{"Price","Off %"}, e -> { double p = parseD(e[0], 0), sv = p * parseD(e[1], 0) / 100; return String.format(Locale.US, "Save: %.2f | Final: %.2f", sv, p - sv); });
        calcCard(a, body, "Loan / EMI", new String[]{"Principal","Annual %","Months"}, e -> { double P = parseD(e[0], 0), r = parseD(e[1], 0) / 1200, n = Math.max(1, parseD(e[2], 12)); double emi = r == 0 ? P / n : P * r * Math.pow(1 + r, n) / (Math.pow(1 + r, n) - 1); return String.format(Locale.US, "Monthly: %.2f | Total: %.2f | Int: %.2f", emi, emi * n, emi * n - P); });
        return null;
    }
    private static void calcCard(MainActivity a, LinearLayout body, String title, String[] hints, java.util.function.Function<EditText[], String> fn) {
        LinearLayout c = addAll(crd(a), tv(a, title, 15, ACC, true)); EditText[] es = new EditText[hints.length]; TextView out = mo(a, "—", 13, TXT);
        for (int i = 0; i < hints.length; i++) { es[i] = num(a, hints[i]); c.addView(es[i]); }
        Runnable r = () -> out.setText(fn.apply(es)); for (EditText e : es) e.addTextChangedListener(new SW(s -> r.run())); c.addView(out); body.addView(c);
    }

    static View wallet(MainActivity a, LinearLayout body) {
        crud(a, body, "wallet", new String[]{"Pass / Card Name", "Code / Number", "Note"}, true, (p, card) -> {
            String nm = p[0], cd = p.length > 1 ? p[1] : "", nt = p.length > 2 ? p[2] : "";
            Button show = bt(a, "Show QR & Barcode", ACC, BG);
            show.setOnClickListener(v -> a.open("💳 " + nm, (act, b2) -> {
                ImageView iv1 = new ImageView(act), iv2 = new ImageView(act); iv1.setBackgroundColor(Color.WHITE); iv2.setBackgroundColor(Color.WHITE);
                try { iv1.setImageBitmap(qrBmp(cd)); } catch (Exception ignored) {} try { iv2.setImageBitmap(code128Bmp(cd)); } catch (Exception ignored) {}
                LinearLayout cc = addAll(crd(act), mo(act, cd, 16, ACC)); cc.addView(iv1, lp(-1, act.dp(220))); cc.addView(iv2, lp(-1, act.dp(90))); b2.addView(cc); return null;
            }));
            addAll(card, tv(a, "💳 " + nm, 15, TXT, true), mo(a, cd + (nt.isEmpty() ? "" : " · " + nt), 12, MUT), show);
        }, null); return null;
    }

    static View portfolio(MainActivity a, LinearLayout body) {
        TextView sum = mo(a, "Value: 0.00", 16, OK); body.addView(sum);
        Runnable upd = () -> {
            double val = 0, cost = 0;
            for (String r : a.sp("port").getString("all", "").split("\n")) { String[] p = r.split("\\|", -1); if (p.length >= 4) try { double q = Double.parseDouble(p[1]), b = Double.parseDouble(p[2]), nw = Double.parseDouble(p[3]); cost += q * b; val += q * nw; } catch (Exception ignored) {} }
            double pnl = val - cost, pct = cost > 0 ? pnl / cost * 100 : 0; sum.setText(String.format(Locale.US, "Value: %.2f | P&L: %+.2f (%+.1f%%)", val, pnl, pct)); sum.setTextColor(pnl >= 0 ? OK : ERR);
        };
        crud(a, body, "port", new String[]{"Symbol / Expense", "Qty (1)", "Buy / Cost", "Now Price (0)"}, false, (p, card) -> {
            double q = 0, b = 0, nw = 0; try { q = Double.parseDouble(p[1]); b = Double.parseDouble(p[2]); nw = Double.parseDouble(p[3]); } catch (Exception ignored) {}
            double pnl = q * (nw - b); addAll(card, tv(a, p[0] + " × " + DF.format(q), 15, TXT, true), mo(a, String.format(Locale.US, "Val: %.2f | P&L: %+.2f", q * nw, pnl), 12, pnl >= 0 ? OK : ERR));
        }, upd); return null;
    }

    static View basesRandom(MainActivity a, LinearLayout body) {
        LinearLayout c = addAll(crd(a), tv(a, "Number Bases", 15, ACC, true));
        EditText[] fs = {et(a,"DEC"), et(a,"HEX"), et(a,"OCT"), et(a,"BIN")}; int[] rx = {10, 16, 8, 2}; boolean[] lk = {false};
        for (int i = 0; i < 4; i++) { final int ix = i; c.addView(fs[i]); fs[i].addTextChangedListener(new SW(s -> { if (lk[0]) return; lk[0] = true; try { long v = Long.parseLong(s.trim(), rx[ix]); for (int j = 0; j < 4; j++) if (j != ix) fs[j].setText(Long.toString(v, rx[j]).toUpperCase(Locale.US)); } catch (Exception ignored) {} lk[0] = false; })); }
        Random rnd = new Random(); TextView big = mo(a, "?", 34, ACC); big.setGravity(Gravity.CENTER);
        Button cn = bt(a, "Coin", CARD2, TXT), d6 = bt(a, "D6", CARD2, TXT), d20 = bt(a, "D20", CARD2, TXT);
        cn.setOnClickListener(v -> big.setText(rnd.nextBoolean() ? "HEADS" : "TAILS"));
        d6.setOnClickListener(v -> big.setText("⚀⚁⚂⚃⚄⚅".charAt(rnd.nextInt(6)) + " " + (1 + rnd.nextInt(6))));
        d20.setOnClickListener(v -> big.setText("D20: " + (1 + rnd.nextInt(20))));
        addAll(body, c, addAll(crd(a), big, rowWt(a, new View[]{cn, d6, d20}))); return null;
    }

    static View mapsGps(MainActivity a, LinearLayout body) {
        if (a.needPerm("android.permission.ACCESS_FINE_LOCATION", 70)) return null;
        TextView info = mo(a, "Waiting for GPS fix…", 13, ACC), nav = mo(a, "Tap waypoint below to navigate", 13, OK);
        List<double[]> pts = new ArrayList<>(); double[] cur = {0, 0, 0}, tgt = {Double.NaN, Double.NaN};
        View plot = new View(a) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            protected void onDraw(Canvas cv) {
                cv.drawColor(0xFF0F172A); float W = getWidth(), H = getHeight(); p.setColor(CARD2); p.setStrokeWidth(2); cv.drawLine(W/2, 0, W/2, H, p); cv.drawLine(0, H/2, W, H/2, p);
                if (pts.size() > 1) {
                    double mnLa=90,mxLa=-90,mnLo=180,mxLo=-180; for (double[] q : pts) { mnLa=Math.min(mnLa,q[0]); mxLa=Math.max(mxLa,q[0]); mnLo=Math.min(mnLo,q[1]); mxLo=Math.max(mxLo,q[1]); }
                    double sp = Math.max(0.0005, Math.max(mxLa - mnLa, mxLo - mnLo)); p.setColor(ACC); p.setStrokeWidth(5);
                    for (int i = 1; i < pts.size(); i++) cv.drawLine((float)((pts.get(i-1)[1]-mnLo)/sp*(W-40)+20), (float)(H-20-(pts.get(i-1)[0]-mnLa)/sp*(H-40)), (float)((pts.get(i)[1]-mnLo)/sp*(W-40)+20), (float)(H-20-(pts.get(i)[0]-mnLa)/sp*(H-40)), p);
                } p.setColor(OK); cv.drawCircle(W / 2, H / 2, 8, p);
            }
        };
        Button park = bt(a, "🚗 Save Parked Car / Here", ACC, BG);
        LinearLayout c = addAll(crd(a), info, nav); c.addView(plot, lp(-1, a.dp(140))); c.addView(park); body.addView(c);
        LocationManager lm = (LocationManager) a.getSystemService(Context.LOCATION_SERVICE);
        LocationListener ll = loc -> {
            cur[0] = loc.getLatitude(); cur[1] = loc.getLongitude(); cur[2] = loc.getAltitude();
            a.sp("gps").edit().putString("lat", String.valueOf(cur[0])).putString("lon", String.valueOf(cur[1])).apply();
            pts.add(new double[]{cur[0], cur[1]}); if (pts.size() > 200) pts.remove(0); plot.invalidate();
            info.setText(String.format(Locale.US, "Lat: %.5f  Lon: %.5f\nSpeed: %.1f km/h  Alt: %.0fm  ±%.0fm", cur[0], cur[1], loc.getSpeed() * 3.6f, cur[2], loc.getAccuracy()));
            if (!Double.isNaN(tgt[0])) { float[] res = new float[2]; Location.distanceBetween(cur[0], cur[1], tgt[0], tgt[1], res); nav.setText(String.format(Locale.US, "→ Target: %.0f m  Bearing: %.0f°", res[0], (res[1] + 360) % 360)); }
        };
        try { if (lm.isProviderEnabled("gps")) lm.requestLocationUpdates("gps", 1500, 1, ll); } catch (Exception ignored) {}
        try { if (lm.isProviderEnabled("network")) lm.requestLocationUpdates("network", 2500, 2, ll); } catch (Exception ignored) {}
        a.addExit(() -> lm.removeUpdates(ll));
        park.setOnClickListener(v -> { if (cur[0] == 0 && cur[1] == 0) { a.toast("No GPS fix"); return; } String s = a.sp("wps").getString("all", ""); a.sp("wps").edit().putString("all", (s.isEmpty() ? "" : s + "\n") + "Parked Car " + new SimpleDateFormat("HH:mm", Locale.US).format(new Date()) + "|" + String.format(Locale.US, "%.5f,%.5f", cur[0], cur[1])).apply(); a.openByName("Maps/GPS"); });
        crud(a, body, "wps", new String[]{"Waypoint Name", "Lat,Lon"}, false, (p, card) -> {
            String co = p.length > 1 ? p[1] : ""; Button go = bt(a, "Navigate: " + co, CARD2, OK);
            go.setOnClickListener(v -> { try { String[] q = co.split(","); tgt[0] = Double.parseDouble(q[0].trim()); tgt[1] = Double.parseDouble(q[1].trim()); nav.setText("Target: " + p[0]); } catch (Exception ignored) {} });
            addAll(card, tv(a, "📍 " + p[0], 14, TXT, true), go);
        }, null); return null;
    }

    static View weather(MainActivity a, LinearLayout body) {
        TextView baro = mo(a, "Barometer: — hPa", 16, ACC), amb = mo(a, "Temp / RH: checking…", 13, MUT), astro = mo(a, "", 13, TXT);
        if (!onSensor(a, 6, v -> baro.setText(String.format(Locale.US, "%.1f hPa · %s", v[0], v[0] > 1020 ? "Fair" : v[0] > 1005 ? "Changeable" : "Rain / Storm")))) baro.setText("No hardware barometer");
        float[] th = {Float.NaN, Float.NaN};
        onSensor(a, 13, v -> { th[0] = v[0]; amb.setText(String.format(Locale.US, "Ambient: %.1f°C  RH: %.0f%%", th[0], th[1])); });
        onSensor(a, 12, v -> { th[1] = v[0]; amb.setText(String.format(Locale.US, "Ambient: %.1f°C  RH: %.0f%%", th[0], th[1])); });
        EditText lat = num(a, "Lat"), lon = num(a, "Lon"); lat.setText(a.sp("gps").getString("lat", "41.01")); lon.setText(a.sp("gps").getString("lon", "28.97"));
        Runnable calcSun = () -> {
            double la = parseD(lat, 41.01), lo = parseD(lon, 28.97); Calendar cal = Calendar.getInstance();
            double decl = Math.toRadians(23.44 * Math.sin(Math.toRadians((360.0 / 365.0) * (cal.get(Calendar.DAY_OF_YEAR) - 81))));
            double hDeg = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, -Math.tan(Math.toRadians(la)) * Math.tan(decl)))));
            double noon = 12.0 + TimeZone.getDefault().getOffset(cal.getTimeInMillis()) / 3600000.0 - lo / 15.0, sr = noon - hDeg / 15.0, ss = noon + hDeg / 15.0;
            double dsn = (cal.getTimeInMillis() / 86400000.0 - 10962.0) % 29.53059; if (dsn < 0) dsn += 29.53059;
            astro.setText(String.format(Locale.US, "Sunrise: %02d:%02d  Noon: %02d:%02d  Sunset: %02d:%02d\nMoon illumination: %d%%",
                ((int)sr+24)%24, (int)((sr%1+1)%1*60), ((int)noon+24)%24, (int)((noon%1+1)%1*60), ((int)ss+24)%24, (int)((ss%1+1)%1*60), (int)Math.round((1-Math.cos(2*Math.PI*dsn/29.53059))*50)));
        };
        lat.addTextChangedListener(new SW(s -> calcSun.run())); lon.addTextChangedListener(new SW(s -> calcSun.run())); calcSun.run();
        body.addView(addAll(crd(a), baro, amb, lat, lon, astro));
        calcCard(a, body, "Dew Point", new String[]{"Temp °C","Humidity %"}, e -> { double T = parseD(e[0], 22), H = Math.max(1, parseD(e[1], 50)), g = Math.log(H/100)+17.62*T/(243.12+T); return String.format(Locale.US, "Dew Point: %.1f°C", 243.12*g/(17.62-g)); });
        return null;
    }

    static View compass(MainActivity a, LinearLayout body) {
        float[] g = new float[3], mf = new float[3], deg = {0}; boolean[] has = {false, false};
        TextView ro = mo(a, "—°", 32, ACC); ro.setGravity(Gravity.CENTER);
        View dial = new View(a) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            protected void onDraw(Canvas cv) {
                float cx = getWidth()/2f, cy = getHeight()/2f, r = Math.min(cx, cy) - 20; p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4); p.setColor(MUT); cv.drawCircle(cx, cy, r, p);
                cv.save(); cv.rotate(-deg[0], cx, cy); p.setStyle(Paint.Style.FILL); p.setStrokeWidth(8); p.setColor(ERR); cv.drawLine(cx, cy-r+16, cx, cy, p);
                p.setColor(TXT); cv.drawLine(cx, cy, cx, cy+r-16, p); p.setTextSize(32); p.setTextAlign(Paint.Align.CENTER); cv.drawText("N", cx, cy-r+42, p); cv.restore();
            }
        };
        LinearLayout c = addAll(crd(a), ro); c.addView(dial, lp(-1, a.dp(240))); body.addView(c);
        Runnable upd = () -> { if (!has[0] || !has[1]) return; float[] R = new float[9], I = new float[9], o = new float[3]; if (SensorManager.getRotationMatrix(R, I, g, mf)) { SensorManager.getOrientation(R, o); deg[0] = (float)((Math.toDegrees(o[0])+360)%360); ro.setText(String.format(Locale.US, "%.0f° %s", deg[0], new String[]{"N","NE","E","SE","S","SW","W","NW"}[Math.round(deg[0]/45f)%8])); dial.invalidate(); } };
        onSensor(a, 1, v -> { System.arraycopy(v, 0, g, 0, 3); has[0] = true; upd.run(); }); onSensor(a, 2, v -> { System.arraycopy(v, 0, mf, 0, 3); has[1] = true; upd.run(); });
        return null;
    }

    static View level(MainActivity a, LinearLayout body) {
        float[] t = {0, 0}; TextView out = mo(a, "X: 0.0°  Y: 0.0°", 20, ACC); out.setGravity(Gravity.CENTER);
        View bub = new View(a) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            protected void onDraw(Canvas cv) {
                float cx = getWidth()/2f, cy = getHeight()/2f, r = Math.min(cx, cy) - 16; p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(MUT); cv.drawCircle(cx, cy, r, p); cv.drawCircle(cx, cy, 30, p);
                p.setStyle(Paint.Style.FILL); p.setColor(Math.abs(t[0]) < 1.5f && Math.abs(t[1]) < 1.5f ? OK : ACC); cv.drawCircle(cx+(t[0]/90f)*(r-20), cy+(t[1]/90f)*(r-20), 22, p);
            }
        };
        EditText eye = num(a, "Phone height (m)"); eye.setText("1.5"); double[] baseA = {0}; TextView trig = mo(a, "Aim base -> Set Base, then Top", 13, TXT);
        Button b1 = bt(a, "1. Set Base", CARD2, ACC), b2 = bt(a, "2. Calc Top", ACC, BG);
        b1.setOnClickListener(v -> { baseA[0] = Math.max(1, 90 - Math.abs(t[1])); trig.setText(String.format(Locale.US, "Dist: %.2f m", parseD(eye, 1.5) * Math.tan(Math.toRadians(baseA[0])))); });
        b2.setOnClickListener(v -> { double d = parseD(eye, 1.5) * Math.tan(Math.toRadians(Math.max(1, baseA[0]))); trig.setText(String.format(Locale.US, "Dist: %.2f m  Height: %.2f m", d, parseD(eye, 1.5) + d * Math.tan(Math.toRadians(Math.abs(t[1]))))); });
        LinearLayout c = addAll(crd(a), out); c.addView(bub, lp(-1, a.dp(190))); addAll(c, eye, rowWt(a, new View[]{b1, b2}), trig); body.addView(c);
        onSensor(a, 1, v -> { float n = (float)Math.max(0.01, Math.sqrt(v[0]*v[0]+v[1]*v[1]+v[2]*v[2])); t[0] = (float)Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, -v[0]/n)))); t[1] = (float)Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, v[1]/n)))); out.setText(String.format(Locale.US, "X: %.1f°  Y: %.1f°", t[0], t[1])); bub.invalidate(); });
        return null;
    }

    static View ruler(MainActivity a, LinearLayout body) {
        DisplayMetrics dm = a.getResources().getDisplayMetrics(); float ppmm = dm.ydpi / 25.4f, ppi = dm.ydpi;
        return new View(a) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            protected void onDraw(Canvas cv) {
                cv.drawColor(BG); p.setColor(TXT); p.setStrokeWidth(2); p.setTextSize(28);
                for (int m = 0; m <= getHeight() / ppmm; m++) { float y = m * ppmm + 20, l = m % 10 == 0 ? 74 : m % 5 == 0 ? 48 : 26; cv.drawLine(0, y, l, y, p); if (m % 10 == 0) cv.drawText((m / 10) + " cm", l + 8, y + 9, p); }
                float w = getWidth(); for (int i = 0; i <= (getHeight() / ppi) * 16; i++) { float y = (i / 16f) * ppi + 20, l = i % 16 == 0 ? 74 : i % 8 == 0 ? 50 : i % 4 == 0 ? 34 : 20; cv.drawLine(w, y, w - l, y, p); if (i % 16 == 0) { p.setTextAlign(Paint.Align.RIGHT); cv.drawText((i / 16) + " in", w - l - 8, y + 9, p); p.setTextAlign(Paint.Align.LEFT); } }
            }
        };
    }

    static View altimeter(MainActivity a, LinearLayout body) {
        TextView big = mo(a, "— hPa / — m", 26, ACC); body.addView(addAll(crd(a), big));
        if (!onSensor(a, 6, v -> big.setText(String.format(Locale.US, "%.1f hPa\nAlt: %.1f m", v[0], SensorManager.getAltitude(1013.25f, v[0]))))) big.setText("Barometer unavailable");
        return null;
    }

    static View dbMeter(MainActivity a, LinearLayout body) {
        TextView db = mo(a, "— dB", 38, ACC), mm = mo(a, "Min: —  Max: —", 13, MUT); db.setGravity(Gravity.CENTER); mm.setGravity(Gravity.CENTER);
        body.addView(addAll(crd(a), db, mm)); if (a.needPerm("android.permission.RECORD_AUDIO", 20)) return null;
        boolean[] run = {true}; double[] mn = {999}, mx = {0}; Handler h = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            int sr = 16000, mb = Math.max(2048, AudioRecord.getMinBufferSize(sr, 16, 2));
            AudioRecord rec; try { rec = new AudioRecord(1, sr, 16, 2, mb); rec.startRecording(); } catch (Exception e) { return; }
            short[] buf = new short[1024];
            while (run[0]) { int n = rec.read(buf, 0, buf.length); if (n > 0) { double s = 0; for (int i = 0; i < n; i++) s += buf[i] * (double) buf[i]; double r = Math.sqrt(s / n), d = r > 1 ? 20 * Math.log10(r) : 0; mn[0] = Math.min(mn[0], d); mx[0] = Math.max(mx[0], d); h.post(() -> { db.setText(String.format(Locale.US, "%.1f dB", d)); mm.setText(String.format(Locale.US, "Min: %.1f  Max: %.1f", mn[0], mx[0])); }); } }
            try { rec.stop(); rec.release(); } catch (Exception ignored) {}
        }).start(); a.addExit(() -> run[0] = false); return null;
    }

    static View luxMeter(MainActivity a, LinearLayout body) { return senCard(a, body, 5, "lux", "Ambient Light"); }
    static View metalDetector(MainActivity a, LinearLayout body) {
        TextView big = mo(a, "— µT", 34, ACC); big.setGravity(Gravity.CENTER); body.addView(addAll(crd(a), big));
        if (!onSensor(a, 2, v -> { double m = Math.sqrt(v[0]*v[0]+v[1]*v[1]+v[2]*v[2]); big.setText(String.format(Locale.US, "%.1f µT", m)); big.setTextColor(m > 100 ? ERR : m > 70 ? WARN : ACC); })) big.setText("No Magnetometer");
        return null;
    }
    static View sensorLab(MainActivity a, LinearLayout body) { senCard(a, body, 8, "cm", "Proximity"); senCard(a, body, 4, "rad/s", "Gyroscope"); senCard(a, body, 9, "m/s²", "Gravity"); senCard(a, body, 10, "m/s²", "Linear Accel"); return null; }
    private static View senCard(MainActivity a, LinearLayout body, int tp, String unit, String lbl) {
        TextView tv = mo(a, lbl + ": —", 14, ACC); body.addView(addAll(crd(a), tv));
        if (!onSensor(a, tp, v -> tv.setText(v.length >= 3 ? String.format(Locale.US, "%s: %.2f, %.2f, %.2f %s", lbl, v[0], v[1], v[2], unit) : String.format(Locale.US, "%s: %.1f %s", lbl, v[0], unit)))) tv.setText(lbl + ": unavailable");
        return null;
    }

    static View healthHub(MainActivity a, LinearLayout body) {
        if (Build.VERSION.SDK_INT >= 29 && a.needPerm("android.permission.ACTIVITY_RECOGNITION", 21)) return null;
        senCard(a, body, 19, "steps", "Steps (since boot)");
        int[] cups = {a.sp("hlt").getInt("cups", 0)}; TextView wtTv = mo(a, "💧 Water: " + cups[0] + " / 8 cups", 18, ACC);
        Button add = bt(a, "+1 Cup", ACC, BG), sub = bt(a, "−1", CARD2, TXT), rst = bt(a, "Reset", CARD2, ERR);
        add.setOnClickListener(v -> { cups[0]++; a.sp("hlt").edit().putInt("cups", cups[0]).apply(); wtTv.setText("💧 Water: " + cups[0] + " / 8 cups"); });
        sub.setOnClickListener(v -> { cups[0] = Math.max(0, cups[0] - 1); a.sp("hlt").edit().putInt("cups", cups[0]).apply(); wtTv.setText("💧 Water: " + cups[0] + " / 8 cups"); });
        rst.setOnClickListener(v -> { cups[0] = 0; a.sp("hlt").edit().putInt("cups", 0).apply(); wtTv.setText("💧 Water: 0 / 8 cups"); });
        body.addView(addAll(crd(a), wtTv, rowWt(a, new View[]{add, sub, rst}, 1.3f, 0.7f, 0.8f)));
        calcCard(a, body, "BMI", new String[]{"Weight (kg)","Height (cm)"}, e -> { double wg = parseD(e[0], 0), h = parseD(e[1], 0)/100; if (wg<=0 || h<=0) return "—"; double b = wg/(h*h); return String.format(Locale.US, "BMI: %.1f (%s)", b, b<18.5?"Under":b<25?"Normal":b<30?"Over":"Obese"); });
        crud(a, body, "meds", new String[]{"Medication / Dose", "Schedule"}, false, (p, card) -> card.addView(tv(a, "💊 " + p[0] + " · " + (p.length > 1 ? p[1] : ""), 14, TXT, true)), null);
        return null;
    }

    static View workout(MainActivity a, LinearLayout body) {
        EditText wk = num(a, "Work s"), rs = num(a, "Rest s"), rd = num(a, "Rounds"); wk.setText("40"); rs.setText("20"); rd.setText("6");
        TextView st = mo(a, "Ready", 28, OK); st.setGravity(Gravity.CENTER); Button go = bt(a, "▶ Start HIIT", ACC, BG);
        body.addView(addAll(crd(a), wk, rs, rd, st, go));
        boolean[] run = {false}, isW = {true}; int[] curR = {1}, sec = {40};
        ticker(a, 1000, () -> {
            if (!run[0]) return; st.setText((isW[0] ? "WORK " : "REST ") + sec[0] + "s (R" + curR[0] + ")"); st.setTextColor(isW[0] ? OK : WARN);
            if (--sec[0] < 0) {
                Vibrator v = (Vibrator) a.getSystemService(Context.VIBRATOR_SERVICE); if (v != null) v.vibrate(VibrationEffect.createOneShot(250, 220));
                if (isW[0]) { isW[0] = false; sec[0] = Math.max(1, (int) parseD(rs, 20)); } else if (++curR[0] <= (int) parseD(rd, 6)) { isW[0] = true; sec[0] = Math.max(1, (int) parseD(wk, 40)); } else { run[0] = false; st.setText("DONE!"); go.setText("▶ Start HIIT"); }
            }
        });
        go.setOnClickListener(v -> { run[0] = !run[0]; go.setText(run[0] ? "■ Stop" : "▶ Start HIIT"); if (run[0]) { curR[0] = 1; isW[0] = true; sec[0] = Math.max(1, (int) parseD(wk, 40)); } });
        return null;
    }

    static View breathe(MainActivity a, LinearLayout body) {
        float[] rf = {0.3f}; String[] lbl = {"Box 4-4-4-4"};
        View anim = new View(a) { final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); protected void onDraw(Canvas cv) { float cx = getWidth()/2f, cy = getHeight()/2f, maxR = Math.min(cx, cy) - 20; p.setColor(0xFF0C4A6E); cv.drawCircle(cx, cy, maxR, p); p.setColor(ACC); cv.drawCircle(cx, cy, maxR*rf[0], p); p.setColor(TXT); p.setTextSize(34); p.setTextAlign(Paint.Align.CENTER); cv.drawText(lbl[0], cx, cy+12, p); } };
        Button go = bt(a, "Start Breathing", ACC, BG); LinearLayout c = crd(a); c.addView(anim, lp(-1, a.dp(240))); c.addView(go); body.addView(c);
        boolean[] run = {false}; long[] t0 = {0};
        ticker(a, 33, () -> {
            if (!run[0]) return; long el = (SystemClock.elapsedRealtime() - t0[0]) % 16000;
            if (el < 4000) { lbl[0] = "Inhale " + (4 - el/1000); rf[0] = 0.3f + 0.65f*(el/4000f); } else if (el < 8000) { lbl[0] = "Hold " + (8 - el/1000); rf[0] = 0.95f; } else if (el < 12000) { lbl[0] = "Exhale " + (12 - el/1000); rf[0] = 0.95f - 0.65f*((el-8000)/4000f); } else { lbl[0] = "Hold " + (16 - el/1000); rf[0] = 0.3f; }
            anim.invalidate();
        });
        go.setOnClickListener(v -> { run[0] = !run[0]; go.setText(run[0] ? "Stop" : "Start Breathing"); if (run[0]) t0[0] = SystemClock.elapsedRealtime(); });
        return null;
    }

    static View safetyIce(MainActivity a, LinearLayout body) {
        EditText bl = et(a, "Blood type"), al = et(a, "Allergies"), ph = et(a, "ICE phone"); ph.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        bl.setText(a.sp("ice").getString("b", "")); al.setText(a.sp("ice").getString("a", "")); ph.setText(a.sp("ice").getString("p", ""));
        Button sv = bt(a, "Save", ACC, BG), dl = bt(a, "📞 Call ICE", OK, BG), sir = bt(a, "🚨 START SIREN", ERR, TXT);
        sv.setOnClickListener(v -> { a.sp("ice").edit().putString("b", bl.getText().toString()).putString("a", al.getText().toString()).putString("p", ph.getText().toString()).apply(); a.toast("Saved"); });
        dl.setOnClickListener(v -> { if (!ph.getText().toString().trim().isEmpty()) a.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + ph.getText().toString().trim()))); });
        boolean[] on = {false}; double[] fph = {0}, ft = {0};
        sir.setOnClickListener(v -> { on[0] = !on[0]; sir.setText(on[0] ? "■ STOP SIREN" : "🚨 START SIREN"); if (on[0]) playPcm(4, on, (buf, sr) -> { double f = 900 + 600 * Math.sin(ft[0] * 6); for (int i = 0; i < buf.length; i++) { buf[i] = (short) (Math.sin(fph[0]) * 31000); fph[0] += 2 * Math.PI * f / sr; } ft[0] += (double) buf.length / sr; }); });
        body.addView(addAll(crd(a), tv(a, "Medical ID (ICE)", 15, ERR, true), bl, al, ph, rowWt(a, new View[]{sv, dl})));
        body.addView(sir, lp(-1, a.dp(54))); a.addExit(() -> on[0] = false); return null;
    }

    static View findMy(MainActivity a, LinearLayout body) {
        if (a.needPerm(Build.VERSION.SDK_INT >= 31 ? "android.permission.BLUETOOTH_SCAN" : "android.permission.ACCESS_FINE_LOCATION", 80)) return null;
        if (Build.VERSION.SDK_INT >= 31 && a.needPerm("android.permission.BLUETOOTH_CONNECT", 81)) return null;
        Button sc = bt(a, "Start BLE Scan", ACC, BG); TextView out = mo(a, "Tap Scan for nearby BLE devices…", 12, TXT); body.addView(addAll(crd(a), sc, out));
        BluetoothManager bm = (BluetoothManager) a.getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothLeScanner bls = (bm != null && bm.getAdapter() != null) ? bm.getAdapter().getBluetoothLeScanner() : null;
        Map<String, String> seen = new LinkedHashMap<>(); boolean[] scanning = {false};
        ScanCallback cb = new ScanCallback() {
            public void onScanResult(int t, ScanResult r) {
                String addr = r.getDevice().getAddress(), nm = ""; try { nm = r.getDevice().getName(); } catch (SecurityException ignored) {}
                seen.put(addr, String.format(Locale.US, "%-16s %ddBm (~%.1fm)", (nm == null || nm.isEmpty()) ? addr : nm, r.getRssi(), Math.pow(10, (-59.0 - r.getRssi()) / 20.0)));
                StringBuilder sb = new StringBuilder(); for (String v : seen.values()) sb.append(v).append("\n"); a.runOnUiThread(() -> out.setText(sb.toString()));
            }
        };
        sc.setOnClickListener(v -> {
            if (bls == null) { out.setText("Turn Bluetooth ON"); return; }
            try { if (!scanning[0]) { seen.clear(); bls.startScan(cb); scanning[0] = true; sc.setText("■ Stop Scan"); } else { bls.stopScan(cb); scanning[0] = false; sc.setText("Start BLE Scan"); } } catch (SecurityException e) { out.setText("Perm needed"); }
        });
        a.addExit(() -> { if (scanning[0] && bls != null) try { bls.stopScan(cb); } catch (Exception ignored) {} }); return null;
    }

    static View flashlight(MainActivity a, LinearLayout body) {
        CameraManager cm = (CameraManager) a.getSystemService(Context.CAMERA_SERVICE);
        String[] cid = {null}; try { for (String id : cm.getCameraIdList()) if (Objects.equals(cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING), 1)) cid[0] = id; } catch (Exception ignored) {}
        boolean[] on = {false}, sos = {false}; Handler h = new Handler(Looper.getMainLooper());
        Button tb = bt(a, "TORCH: OFF", CARD2, TXT), sb = bt(a, "SOS Strobe: OFF", CARD2, WARN), wb = bt(a, "Screen Light", ACC, BG);
        View sl = new View(a); sl.setBackgroundColor(Color.WHITE); sl.setVisibility(View.GONE);
        Runnable setT = () -> { if (cid[0] != null) try { cm.setTorchMode(cid[0], on[0]); } catch (Exception ignored) {} };
        int[] pat = {200,200,200,200,200,400,600,200,600,200,600,400,200,200,200,200,200,900}, pi = {0};
        Runnable slp = new Runnable() { public void run() { if (!sos[0]) return; on[0] = pi[0] % 2 == 0; setT.run(); h.postDelayed(this, pat[pi[0]++ % pat.length]); } };
        tb.setOnClickListener(v -> { sos[0] = false; on[0] = !on[0]; setT.run(); tb.setText(on[0] ? "TORCH: ON" : "TORCH: OFF"); tb.setBackground(rr(on[0] ? ACC : CARD2, 10)); tb.setTextColor(on[0] ? BG : TXT); });
        sb.setOnClickListener(v -> { sos[0] = !sos[0]; sb.setText(sos[0] ? "SOS: ON" : "SOS: OFF"); if (sos[0]) { pi[0] = 0; slp.run(); } else { on[0] = false; setT.run(); } });
        wb.setOnClickListener(v -> sl.setVisibility(sl.getVisibility() == 0 ? 8 : 0));
        LinearLayout c = crd(a); c.addView(tb, lp(-1, a.dp(60))); addAll(c, sb, wb); c.addView(sl, lp(-1, a.dp(220))); body.addView(c);
        a.addExit(() -> { sos[0] = false; h.removeCallbacksAndMessages(null); on[0] = false; setT.run(); }); return null;
    }

    static View qrBarcode(MainActivity a, LinearLayout body) {
        EditText et = et(a, "Text / URL (<= 78 bytes)"); et.setText("https://github.com/ycftbwc/birtoolbox");
        Button gen = bt(a, "Generate QR & Barcode", ACC, BG); ImageView iv1 = new ImageView(a), iv2 = new ImageView(a); iv1.setBackgroundColor(Color.WHITE); iv2.setBackgroundColor(Color.WHITE);
        TextView inf = mo(a, "", 11, MUT);
        Runnable go = () -> { try { iv1.setImageBitmap(qrBmp(et.getText().toString())); iv2.setImageBitmap(code128Bmp(et.getText().toString())); inf.setText("QR + Code 128B"); } catch (Exception e) { inf.setText(e.getMessage()); } };
        gen.setOnClickListener(v -> go.run()); LinearLayout c = addAll(crd(a), et, gen); c.addView(iv1, lp(-1, a.dp(230))); c.addView(iv2, lp(-1, a.dp(80))); c.addView(inf);
        go.run(); body.addView(c); return null;
    }

    static View colorPicker(MainActivity a, LinearLayout body) {
        View sw = new View(a); int[] rgb = {56, 189, 248}; TextView hx = mo(a, "#38BDF8", 15, TXT); hx.setGravity(Gravity.CENTER);
        Runnable u = () -> { sw.setBackground(rr(Color.rgb(rgb[0], rgb[1], rgb[2]), 14)); hx.setText(String.format(Locale.US, "#%02X%02X%02X  rgb(%d,%d,%d)", rgb[0], rgb[1], rgb[2], rgb[0], rgb[1], rgb[2])); };
        Button cp = bt(a, "Copy HEX", ACC, BG); cp.setOnClickListener(v -> copy(a, hx.getText().toString().substring(0, 7)));
        LinearLayout c = crd(a); c.addView(sw, lp(-1, a.dp(100))); c.addView(hx);
        for (int i = 0; i < 3; i++) { final int ix = i; c.addView(sld(a, 255, rgb[i], p -> { rgb[ix] = p; u.run(); })); }
        c.addView(cp); u.run(); body.addView(c); return null;
    }

    static View irRemote(MainActivity a, LinearLayout body) {
        ConsumerIrManager ir = (ConsumerIrManager) a.getSystemService(Context.CONSUMER_IR_SERVICE); boolean ok = ir != null && ir.hasIrEmitter();
        String[] lbs = {"⏻ Power","🔇 Mute","🔊 Vol+","🔉 Vol−","▲ Ch+","▼ Ch−","📺 Input","OK"};
        int[] nec = {0x20DF10EF,0x20DF906F,0x20DF40BF,0x20DFC03F,0x20DF00FF,0x20DF807F,0x20DFD02F,0x20DF22DD};
        GridLayout g = new GridLayout(a); g.setColumnCount(2);
        for (int i = 0; i < lbs.length; i++) { final int code = nec[i]; Button b = bt(a, lbs[i], i == 0 ? ERR : CARD2, TXT); b.setOnClickListener(v -> { if (ok) { ir.transmit(38000, necPat(code)); a.toast("IR sent"); } }); addGrid(a, g, b, a.dp(46), 3); }
        EditText hex = et(a, "Custom 32-bit NEC hex (20DF10EF)"); Button snd = bt(a, "Transmit NEC", ACC, BG);
        snd.setOnClickListener(v -> { if (ok) try { ir.transmit(38000, necPat((int) Long.parseLong(hex.getText().toString().trim(), 16))); a.toast("Sent"); } catch (Exception e) { a.toast("Bad hex"); } });
        body.addView(addAll(crd(a), tv(a, ok ? "✓ IR Blaster Ready (NEC 38 kHz)" : "✗ No IR emitter", 14, ok ? OK : ERR, true), g, hex, snd)); return null;
    }
    private static int[] necPat(int code) { int[] p = new int[68]; p[0] = 9000; p[1] = 4500; for (int i = 0; i < 32; i++) { p[2+i*2] = 560; p[3+i*2] = ((code>>(31-i))&1) == 1 ? 1690 : 560; } p[66] = 560; p[67] = 40000; return p; }

    static View nfcReader(MainActivity a, LinearLayout body) {
        NfcAdapter nfc = NfcAdapter.getDefaultAdapter(a);
        TextView out = mo(a, nfc == null ? "No NFC hardware" : nfc.isEnabled() ? "Tap any NFC tag…" : "Enable NFC in Settings", 13, ACC);
        out.setTextIsSelectable(true); body.addView(addAll(crd(a), out));
        a.setNfc(intent -> {
            Tag tag = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG); if (tag == null) return;
            StringBuilder sb = new StringBuilder("UID: "); for (byte b : tag.getId()) sb.append(String.format("%02X:", b));
            sb.append("\nTechs: ").append(Arrays.toString(tag.getTechList())).append("\n");
            Parcelable[] msgs = intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES);
            if (msgs != null) for (Parcelable m : msgs) for (NdefRecord r : ((NdefMessage) m).getRecords()) sb.append("NDEF: ").append(new String(r.getPayload(), StandardCharsets.UTF_8)).append("\n");
            out.setText(sb.toString());
        }); return null;
    }

    static View controls(MainActivity a, LinearLayout body) {
        LinearLayout c = addAll(crd(a), tv(a, "Brightness & Volumes", 15, ACC, true), tv(a, "Brightness", 12, MUT, false),
            sld(a, 100, 70, p -> { WindowManager.LayoutParams lp = a.getWindow().getAttributes(); lp.screenBrightness = Math.max(0.02f, p / 100f); a.getWindow().setAttributes(lp); }));
        AudioManager am = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE); int[] stms = {3, 2, 4}; String[] nms = {"Media","Ring","Alarm"};
        for (int i = 0; i < 3; i++) { final int st = stms[i]; addAll(c, tv(a, nms[i], 12, MUT, false), sld(a, am.getStreamMaxVolume(st), am.getStreamVolume(st), p -> am.setStreamVolume(st, p, 0))); }
        String[][] acts = {{"Wi-Fi",Settings.ACTION_WIFI_SETTINGS},{"Bluetooth",Settings.ACTION_BLUETOOTH_SETTINGS},{"Display",Settings.ACTION_DISPLAY_SETTINGS},{"Sound",Settings.ACTION_SOUND_SETTINGS},{"Battery",Settings.ACTION_BATTERY_SAVER_SETTINGS},{"Storage",Settings.ACTION_INTERNAL_STORAGE_SETTINGS},{"Apps",Settings.ACTION_APPLICATION_SETTINGS},{"Security",Settings.ACTION_SECURITY_SETTINGS}};
        GridLayout g = new GridLayout(a); g.setColumnCount(2);
        for (String[] ac : acts) { Button b = bt(a, ac[0], CARD2, TXT); b.setOnClickListener(v -> { try { a.startActivity(new Intent(ac[1])); } catch (Exception ignored) {} }); addGrid(a, g, b, a.dp(42), 2); }
        addAll(body, c, addAll(crd(a), tv(a, "System Settings", 15, ACC, true), g)); return null;
    }

    static View deviceCare(MainActivity a, LinearLayout body) {
        ActivityManager am = (ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE); ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo(); am.getMemoryInfo(mi);
        StatFs sf = new StatFs(Environment.getDataDirectory().getPath()); DisplayMetrics dm = a.getResources().getDisplayMetrics();
        Intent bat = a.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED)); SensorManager sm = (SensorManager) a.getSystemService(Context.SENSOR_SERVICE);
        StringBuilder lfb = new StringBuilder(); File[] dfs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).listFiles();
        if (dfs != null) for (File f : dfs) if (f.isFile() && f.length() > 1_000_000) lfb.append(String.format(Locale.US, "%.1fMB  %s\n", f.length() / 1e6, f.getName()));
        LinearLayout apps = addAll(crd(a), tv(a, "Installed Apps", 15, ACC, true)); PackageManager pm = a.getPackageManager();
        List<ResolveInfo> ris = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        ris.sort((x, y) -> x.loadLabel(pm).toString().compareToIgnoreCase(y.loadLabel(pm).toString()));
        for (ResolveInfo ri : ris) {
            String pkg = ri.activityInfo.packageName; LinearLayout row = row(a, 4); row.addView(tv(a, ri.loadLabel(pm).toString(), 13, TXT, false), wt(1));
            Button op = bt(a, "Open", CARD2, ACC), inf = bt(a, "Info", CARD2, MUT);
            op.setOnClickListener(v -> { Intent i = pm.getLaunchIntentForPackage(pkg); if (i != null) a.startActivity(i); });
            inf.setOnClickListener(v -> a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg))));
            row.addView(op, lp(-2, a.dp(32))); row.addView(inf, lp(-2, a.dp(32))); apps.addView(row);
        }
        addAll(body,
            addAll(crd(a), mo(a, String.format(Locale.US, "Device: %s %s\nAndroid: %s (API %d) · %d cores\nRAM: %.2f/%.2f GB · Storage: %.1f/%.1f GB\nDisplay: %dx%d (%.0fdpi)\nBattery: %d%% · %.1f°C · %dmV\nSensors: %d",
                Build.MANUFACTURER, Build.MODEL, Build.VERSION.RELEASE, Build.VERSION.SDK_INT, Runtime.getRuntime().availableProcessors(),
                mi.availMem/1e9, mi.totalMem/1e9, sf.getAvailableBytes()/1e9, sf.getTotalBytes()/1e9, dm.widthPixels, dm.heightPixels, dm.xdpi,
                bat != null ? bat.getIntExtra("level", -1) : -1, bat != null ? bat.getIntExtra("temperature", 0)/10f : 0f, bat != null ? bat.getIntExtra("voltage", 0) : 0, sm.getSensorList(Sensor.TYPE_ALL).size()), 12, TXT)),
            addAll(crd(a), tv(a, "Large Files (>1MB in Downloads)", 14, ACC, true), mo(a, lfb.length() == 0 ? "None accessible" : lfb.toString(), 11, MUT)), apps);
        return null;
    }

    static View shortcuts(MainActivity a, LinearLayout body) {
        AudioManager am = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
        Button n = bt(a, "🌙 Night (Dim + Mute + Noise)", CARD2, TXT), s = bt(a, "📚 Study (Mute + Timer)", CARD2, TXT), e = bt(a, "🚨 Emergency (Max + ICE)", ERR, TXT), sc = bt(a, "📄 Quick Doc Scan", CARD2, ACC);
        n.setOnClickListener(v -> { WindowManager.LayoutParams lp = a.getWindow().getAttributes(); lp.screenBrightness = 0.05f; a.getWindow().setAttributes(lp); am.setStreamVolume(3, 0, 0); a.openByName("Sounds"); });
        s.setOnClickListener(v -> { am.setStreamVolume(3, 0, 0); a.openByName("Timer"); });
        e.setOnClickListener(v -> { WindowManager.LayoutParams lp = a.getWindow().getAttributes(); lp.screenBrightness = 1f; a.getWindow().setAttributes(lp); a.openByName("Safety/ICE"); });
        sc.setOnClickListener(v -> a.openByName("Doc Scan"));
        body.addView(addAll(crd(a), tv(a, "1-Tap Offline Modes", 15, ACC, true), n, s, e, sc));
        crud(a, body, "routines", new String[]{"Routine Name", "Steps"}, false, (p, card) -> addAll(card, tv(a, "⚡ " + p[0], 14, ACC, true), tv(a, p.length > 1 ? p[1] : "", 12, TXT, false)), null);
        return null;
    }

    static View lanTips(MainActivity a, LinearLayout body) {
        ConnectivityManager cm = (ConnectivityManager) a.getSystemService(Context.CONNECTIVITY_SERVICE);
        WifiManager wm = (WifiManager) a.getApplicationContext().getSystemService(Context.WIFI_SERVICE); StringBuilder sb = new StringBuilder();
        try {
            LinkProperties lp = cm.getLinkProperties(cm.getActiveNetwork());
            if (lp != null) sb.append("If: ").append(lp.getInterfaceName()).append("\nIPs: ").append(lp.getLinkAddresses()).append("\nDNS: ").append(lp.getDnsServers()).append("\n");
            WifiInfo wi = wm != null ? wm.getConnectionInfo() : null;
            if (wi != null) sb.append("Speed: ").append(wi.getLinkSpeed()).append(" Mbps · ").append(wi.getRssi()).append(" dBm · ").append(wi.getFrequency()).append(" MHz\n");
        } catch (Exception e) { sb.append("No active link\n"); }
        addAll(body, addAll(crd(a), tv(a, "Wi-Fi / LAN Info (Offline)", 15, ACC, true), mo(a, sb.toString(), 12, TXT)),
            addAll(crd(a), tv(a, "Offline Emergency & Reference", 15, ACC, true), mo(a, "Emergency: 112 (EU/TR) · 911 (US) · 999 (UK) · 110/119 (JP)\nCodes: *#06# (IMEI) · *#*#4636#*#* (Testing)\nNATO: Alfa Bravo Charlie Delta Echo Foxtrot Golf Hotel India Juliett Kilo Lima Mike November Oscar Papa Quebec Romeo Sierra Tango Uniform Victor Whiskey Xray Yankee Zulu\nFirst Aid: CPR 30 compressions (100-120/m) + 2 breaths; Burns: cool water 20m.", 12, TXT)));
        return null;
    }

    static Bitmap qrBmp(String txt) {
        byte[] msg = txt.getBytes(StandardCharsets.UTF_8);
        int[] cap={0,17,32,53,78}, tdc={0,19,34,55,80}, ecc={0,7,10,15,20}, aln={0,-1,18,22,26}, exp=new int[512], log=new int[256];
        int x = 1; for (int i = 0; i < 255; i++) { exp[i] = x; log[x] = i; x <<= 1; if (x >= 256) x ^= 0x11d; }
        for (int i = 255; i < 512; i++) exp[i] = exp[i - 255];
        int ver = 0; for (int v = 1; v <= 4; v++) if (msg.length <= cap[v]) { ver = v; break; }
        if (ver == 0) throw new IllegalArgumentException("Max 78 bytes for QR");
        int dc = tdc[ver], el = ecc[ver]; int[] bits = new int[(dc + el) * 8]; int bp = 0;
        for (int i = 3; i >= 0; i--) bits[bp++] = (4 >> i) & 1; for (int i = 7; i >= 0; i--) bits[bp++] = (msg.length >> i) & 1;
        for (byte b : msg) for (int i = 7; i >= 0; i--) bits[bp++] = (b >> i) & 1;
        for (int i = 0; i < 4 && bp < dc * 8; i++) bits[bp++] = 0; while (bp % 8 != 0) bits[bp++] = 0;
        int pad = 0xEC; while (bp < dc * 8) { for (int i = 7; i >= 0; i--) bits[bp++] = (pad >> i) & 1; pad = pad == 0xEC ? 0x11 : 0xEC; }
        byte[] dcw = new byte[dc]; for (int i = 0; i < dc; i++) { int v = 0; for (int k = 0; k < 8; k++) v = (v << 1) | bits[i * 8 + k]; dcw[i] = (byte) v; }
        int[] gen = {1}; for (int i = 0; i < el; i++) { int[] ng = new int[gen.length + 1]; for (int j = 0; j < gen.length; j++) { ng[j] ^= gen[j]; if (gen[j] != 0) ng[j + 1] ^= exp[log[gen[j]] + i]; } gen = ng; }
        int[] rem = new int[el]; for (byte b : dcw) { int f = (b & 0xFF) ^ rem[0]; System.arraycopy(rem, 1, rem, 0, el - 1); rem[el - 1] = 0; for (int j = 0; j < el; j++) if (f != 0 && gen[j + 1] != 0) rem[j] ^= exp[log[gen[j + 1]] + log[f]]; }
        byte[] all = new byte[dc + el]; System.arraycopy(dcw, 0, all, 0, dc); for (int i = 0; i < el; i++) all[dc + i] = (byte) rem[i];
        int n = 17 + 4 * ver; boolean[][] m = new boolean[n][n], fn = new boolean[n][n];
        for (int[] o : new int[][]{{0,0},{n-7,0},{0,n-7}}) for (int y = -1; y <= 7; y++) for (int xx = -1; xx <= 7; xx++) { int py=o[0]+y, px=o[1]+xx; if (py>=0&&px>=0&&py<n&&px<n) { m[py][px]=(y>=0&&y<=6&&xx>=0&&xx<=6)&&(y==0||y==6||xx==0||xx==6||(y>=2&&y<=4&&xx>=2&&xx<=4)); fn[py][px]=true; } }
        for (int i = 8; i < n - 8; i++) { m[6][i]=i%2==0; fn[6][i]=true; m[i][6]=i%2==0; fn[i][6]=true; }
        if (aln[ver] > 0) for (int y = -2; y <= 2; y++) for (int xx = -2; xx <= 2; xx++) { m[aln[ver]+y][aln[ver]+xx] = Math.max(Math.abs(y), Math.abs(xx)) != 1; fn[aln[ver]+y][aln[ver]+xx] = true; }
        m[n-8][8]=true; fn[n-8][8]=true; for (int i = 0; i < 9; i++) if (i != 6) { fn[8][i] = true; fn[i][8] = true; } for (int i = 0; i < 8; i++) { fn[8][n-1-i] = true; fn[n-1-i][8] = true; }
        int bi = 0; boolean up = true;
        for (int xx = n - 1; xx >= 1; xx -= 2) { if (xx == 6) xx--; for (int r = 0; r < n; r++) { int y = up ? n - 1 - r : r; for (int k = 0; k < 2; k++) if (!fn[y][xx - k]) { boolean bit = bi < all.length * 8 && ((all[bi / 8] >> (7 - bi % 8)) & 1) == 1; m[y][xx - k] = ((y + xx - k) % 2 == 0) != bit; bi++; } } up = !up; }
        int fmt = 0x77C4;
        for (int i = 0; i <= 5; i++) m[8][i] = ((fmt >> (14 - i)) & 1) == 1; m[8][7] = ((fmt >> 8) & 1) == 1; m[8][8] = ((fmt >> 7) & 1) == 1; m[7][8] = ((fmt >> 6) & 1) == 1;
        for (int i = 0; i < 6; i++) m[5 - i][8] = ((fmt >> (5 - i)) & 1) == 1; for (int i = 0; i < 8; i++) m[8][n - 1 - i] = ((fmt >> i) & 1) == 1; for (int i = 0; i < 7; i++) m[n - 7 + i][8] = ((fmt >> (14 - i)) & 1) == 1;
        int q = 2, sc = 10; Bitmap bmp = Bitmap.createBitmap((n + 2 * q) * sc, (n + 2 * q) * sc, Bitmap.Config.RGB_565);
        Canvas cv = new Canvas(bmp); cv.drawColor(Color.WHITE); Paint p = new Paint(); p.setColor(Color.BLACK);
        for (int y = 0; y < n; y++) for (int xx = 0; xx < n; xx++) if (m[y][xx]) cv.drawRect((xx + q) * sc, (y + q) * sc, (xx + q + 1) * sc, (y + q + 1) * sc, p);
        return bmp;
    }

    private static final String[] C128 = {"212222","222122","222221","121223","121322","131222","122213","122312","132212","221213","221312","231212","112232","122132","122231","113222","123122","123221","223211","221132","221231","213212","223112","312131","311222","321122","321221","312212","322112","322211","212123","212321","232121","111323","131123","131321","112313","132113","132311","211313","231113","231311","112133","112331","132131","113123","113321","133121","313121","211331","231131","213113","213311","213131","311123","311321","331121","312113","312311","332111","314111","221411","431111","111224","111422","121124","121421","141122","141221","112214","112412","122114","122411","142112","142211","241211","221114","413111","241112","134111","111242","121142","121241","114212","124112","124211","411212","421112","421211","212141","214121","412121","111143","111341","131141","114113","114311","411113","411311","113141","114131","311141","411131","211412","211214","211232","2331112"};
    static Bitmap code128Bmp(String txt) {
        if (txt.isEmpty()) txt = "0"; StringBuilder pat = new StringBuilder(C128[104]); int sum = 104;
        for (int i = 0; i < txt.length(); i++) { int v = Math.max(0, Math.min(94, txt.charAt(i) - 32)); pat.append(C128[v]); sum += v * (i + 1); }
        pat.append(C128[sum % 103]).append(C128[106]); int w = 0; for (int i = 0; i < pat.length(); i++) w += pat.charAt(i) - '0';
        int sc = 4; Bitmap bmp = Bitmap.createBitmap((w + 10) * sc, 120, Bitmap.Config.RGB_565);
        Canvas cv = new Canvas(bmp); cv.drawColor(Color.WHITE); Paint p = new Paint(); p.setColor(Color.BLACK); int x = 5 * sc;
        for (int i = 0; i < pat.length(); i++) { int bw = (pat.charAt(i) - '0') * sc; if (i % 2 == 0) cv.drawRect(x, 10, x + bw, 110, p); x += bw; }
        return bmp;
    }

    private static final String C39_C = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-. $/+%*";
    private static final int[] C39_P = {0x034,0x121,0x061,0x160,0x031,0x130,0x070,0x025,0x124,0x064,0x109,0x049,0x148,0x019,0x118,0x058,0x00D,0x10C,0x04C,0x01C,0x103,0x043,0x142,0x013,0x112,0x052,0x007,0x106,0x046,0x016,0x181,0x0C1,0x1C0,0x091,0x190,0x0D0,0x085,0x184,0x0C4,0x0A8,0x0A2,0x08A,0x02A,0x094};
    static String decode1D(byte[] row) {
        int mn = 255, mx = 0; for (byte b : row) { int v = b & 0xFF; if (v < mn) mn = v; if (v > mx) mx = v; }
        if (mx - mn < 45) return null; int th = (mn + mx) / 2;
        List<Integer> runs = new ArrayList<>(); boolean cur = (row[0] & 0xFF) < th; int cnt = 0;
        for (byte b : row) { boolean dk = (b & 0xFF) < th; if (dk == cur) cnt++; else { runs.add(cnt); cur = dk; cnt = 1; } }
        runs.add(cnt); int start = (row[0] & 0xFF) < th ? 0 : 1;
        for (int i = start; i + 9 <= runs.size(); i += 2) if (matchC39(runs, i) == '*') {
            StringBuilder sb = new StringBuilder();
            for (int j = i + 10; j + 9 <= runs.size(); j += 10) { char c = matchC39(runs, j); if (c == 0) break; if (c == '*') return sb.length() > 0 ? sb.toString() : null; sb.append(c); }
        }
        return null;
    }
    private static char matchC39(List<Integer> r, int off) {
        int[] s = new int[9]; for (int i = 0; i < 9; i++) s[i] = r.get(off + i);
        int[] cp = s.clone(); Arrays.sort(cp); int mid = (cp[5] + cp[6]) / 2, pat = 0;
        for (int i = 0; i < 9; i++) pat = (pat << 1) | (s[i] > mid ? 1 : 0);
        for (int i = 0; i < C39_P.length; i++) if (C39_P[i] == pat) return C39_C.charAt(i);
        return 0;
    }
}
