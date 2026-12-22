package com.birtoolbox;

import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import java.text.DecimalFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

class ToolsMath {
    private static final DecimalFormat DF = new DecimalFormat("0.########");

    // 1. Scientific & Basic Calculator
    static View calculator(MainActivity a, LinearLayout body) {
        final StringBuilder expr = new StringBuilder();
        LinearLayout disp = MainActivity.card(a);
        TextView exprTv = MainActivity.mono(a, "0", 20, MainActivity.MUTED);
        exprTv.setGravity(Gravity.END);
        TextView resTv = MainActivity.mono(a, "", 32, MainActivity.TEXT);
        resTv.setGravity(Gravity.END);
        TextView histTv = MainActivity.mono(a, a.prefs("calc").getString("h", ""), 12, MainActivity.MUTED);
        disp.addView(histTv);
        disp.addView(exprTv);
        disp.addView(resTv);
        body.addView(disp);

        final Runnable evalLive = () -> {
            String s = expr.toString();
            exprTv.setText(s.isEmpty() ? "0" : s);
            if (s.isEmpty()) { resTv.setText(""); return; }
            try {
                double v = eval(s);
                resTv.setText(Double.isNaN(v) || Double.isInfinite(v) ? "Error" : DF.format(v));
            } catch (Exception e) {
                resTv.setText("");
            }
        };

        String[] keys = {
            "sin(", "cos(", "tan(", "√(", "ln(",
            "(", ")", "^", "π", "e",
            "C", "⌫", "%", "÷", "×",
            "7", "8", "9", "-", "log(",
            "4", "5", "6", "+", "!",
            "1", "2", "3", ".", "="
        };
        GridLayout g = new GridLayout(a);
        g.setColumnCount(5);
        for (String k : keys) {
            int bg = MainActivity.CARD2;
            if (k.equals("=")) bg = MainActivity.ACCENT;
            else if (k.equals("C")) bg = MainActivity.DANGER;
            else if ("+-×÷^%!".contains(k)) bg = 0xFF1E3A5F;
            Button b = MainActivity.btn(a, k, bg, k.equals("=") ? MainActivity.BG : MainActivity.TEXT);
            b.setTextSize(16);
            b.setOnClickListener(v -> {
                if (k.equals("C")) { expr.setLength(0); resTv.setText(""); }
                else if (k.equals("⌫")) { if (expr.length() > 0) expr.deleteCharAt(expr.length() - 1); }
                else if (k.equals("=")) {
                    try {
                        double val = eval(expr.toString());
                        String out = DF.format(val);
                        String h = expr + " = " + out;
                        histTv.setText(h);
                        a.prefs("calc").edit().putString("h", h).apply();
                        expr.setLength(0);
                        expr.append(out);
                    } catch (Exception e) { resTv.setText("Error"); return; }
                } else expr.append(k);
                evalLive.run();
            });
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = 0; glp.height = a.dp(54);
            glp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            glp.setMargins(a.dp(3), a.dp(3), a.dp(3), a.dp(3));
            g.addView(b, glp);
        }
        body.addView(g);
        return null;
    }

    // Compact recursive-descent expression parser
    static double eval(String raw) {
        final String s = raw.replace("×", "*").replace("÷", "/").replace("√", "sqrt")
            .replace("π", String.valueOf(Math.PI)).replace(" ", "")
            .replaceAll("(?<![a-zA-Z])e(?![a-zA-Z])", String.valueOf(Math.E));
        return new Object() {
            int pos = -1, ch;
            void next() { ch = (++pos < s.length()) ? s.charAt(pos) : -1; }
            boolean eat(int c) {
                while (ch == ' ') next();
                if (ch == c) { next(); return true; }
                return false;
            }
            double parse() {
                next();
                double x = parseExpr();
                if (pos < s.length()) throw new RuntimeException("Unexpected: " + (char) ch);
                return x;
            }
            double parseExpr() {
                double x = parseTerm();
                for (;;) {
                    if (eat('+')) x += parseTerm();
                    else if (eat('-')) x -= parseTerm();
                    else return x;
                }
            }
            double parseTerm() {
                double x = parseFactor();
                for (;;) {
                    if (eat('*')) x *= parseFactor();
                    else if (eat('/')) x /= parseFactor();
                    else if (eat('%')) x %= parseFactor();
                    else return x;
                }
            }
            double parseFactor() {
                if (eat('+')) return parseFactor();
                if (eat('-')) return -parseFactor();
                double x;
                int start = pos;
                if (eat('(')) {
                    x = parseExpr();
                    eat(')');
                } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                    while ((ch >= '0' && ch <= '9') || ch == '.') next();
                    x = Double.parseDouble(s.substring(start, pos));
                } else if (ch >= 'a' && ch <= 'z') {
                    while (ch >= 'a' && ch <= 'z') next();
                    String fn = s.substring(start, pos);
                    x = parseFactor();
                    switch (fn) {
                        case "sqrt": x = Math.sqrt(x); break;
                        case "sin": x = Math.sin(Math.toRadians(x)); break;
                        case "cos": x = Math.cos(Math.toRadians(x)); break;
                        case "tan": x = Math.tan(Math.toRadians(x)); break;
                        case "ln": x = Math.log(x); break;
                        case "log": x = Math.log10(x); break;
                        default: throw new RuntimeException("Unknown fn: " + fn);
                    }
                } else throw new RuntimeException("Bad char: " + (char) ch);
                if (eat('!')) {
                    double f = 1;
                    for (int i = 2; i <= (int) x && i <= 170; i++) f *= i;
                    x = f;
                }
                if (eat('^')) x = Math.pow(x, parseFactor());
                return x;
            }
        }.parse();
    }

    // 2. Unit Converter
    private static final String[] CATS = {"Length", "Weight", "Temperature", "Speed", "Volume", "Data", "Time", "Area", "Pressure"};
    private static final String[][] UNITS = {
        {"m", "km", "cm", "mm", "mi", "yd", "ft", "in"},
        {"kg", "g", "mg", "lb", "oz", "t"},
        {"°C", "°F", "K"},
        {"m/s", "km/h", "mph", "kn"},
        {"L", "mL", "m³", "gal", "qt", "cup", "fl oz"},
        {"B", "KB", "MB", "GB", "TB", "bit"},
        {"s", "min", "h", "d", "wk", "yr"},
        {"m²", "km²", "cm²", "ha", "ac", "ft²"},
        {"Pa", "kPa", "hPa", "bar", "psi", "atm"}
    };
    private static final double[][] FACTORS = {
        {1, 1000, 0.01, 0.001, 1609.344, 0.9144, 0.3048, 0.0254},
        {1, 0.001, 1e-6, 0.45359237, 0.02834952, 1000},
        {1, 1, 1},
        {1, 1 / 3.6, 0.44704, 0.514444},
        {1, 0.001, 1000, 3.78541178, 0.94635295, 0.23658824, 0.02957353},
        {1, 1024, 1048576, 1073741824.0, 1099511627776.0, 0.125},
        {1, 60, 3600, 86400, 604800, 31557600},
        {1, 1e6, 1e-4, 10000, 4046.85642, 0.09290304},
        {1, 1000, 100, 1e5, 6894.757, 101325}
    };

    static View unitConverter(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        Spinner catSp = new Spinner(a);
        catSp.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, CATS));
        c.addView(catSp);

        EditText valEt = MainActivity.input(a, "Value");
        valEt.setText("1");
        valEt.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        c.addView(valEt);

        Spinner fromSp = new Spinner(a);
        c.addView(fromSp);
        TextView outTv = MainActivity.mono(a, "", 15, MainActivity.TEXT);
        c.addView(outTv);

        final Runnable calc = () -> {
            int ci = catSp.getSelectedItemPosition();
            int fi = Math.max(0, fromSp.getSelectedItemPosition());
            double v;
            try { v = Double.parseDouble(valEt.getText().toString()); } catch (Exception e) { outTv.setText("—"); return; }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < UNITS[ci].length; i++) {
                double r;
                if (ci == 2) { // Temperature
                    double k = fi == 0 ? v + 273.15 : fi == 1 ? (v - 32) * 5 / 9 + 273.15 : v;
                    r = i == 0 ? k - 273.15 : i == 1 ? (k - 273.15) * 9 / 5 + 32 : k;
                } else {
                    r = v * FACTORS[ci][fi] / FACTORS[ci][i];
                }
                sb.append(String.format(Locale.US, "%-6s %s\n", UNITS[ci][i], DF.format(r)));
            }
            outTv.setText(sb.toString());
        };
        catSp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                fromSp.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, UNITS[pos]));
                calc.run();
            }
            public void onNothingSelected(AdapterView<?> p) {}
        });
        fromSp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { calc.run(); }
            public void onNothingSelected(AdapterView<?> p) {}
        });
        valEt.addTextChangedListener(new MainActivity.SimpleWatcher(s -> calc.run()));
        body.addView(c);
        return null;
    }

    // 3. Number Base Converter (DEC/HEX/OCT/BIN)
    static View baseConverter(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        EditText dec = MainActivity.input(a, "Decimal");
        EditText hex = MainActivity.input(a, "Hexadecimal");
        EditText oct = MainActivity.input(a, "Octal");
        EditText bin = MainActivity.input(a, "Binary");
        final boolean[] lock = {false};
        final EditText[] fields = {dec, hex, oct, bin};
        final int[] radices = {10, 16, 8, 2};
        final String[] labels = {"DEC (10)", "HEX (16)", "OCT (8)", "BIN (2)"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            c.addView(MainActivity.tv(a, labels[i], 12, MainActivity.MUTED, true));
            c.addView(fields[i]);
            fields[i].addTextChangedListener(new MainActivity.SimpleWatcher(s -> {
                if (lock[0]) return;
                lock[0] = true;
                try {
                    if (s.trim().isEmpty()) {
                        for (int j = 0; j < 4; j++) if (j != idx) fields[j].setText("");
                    } else {
                        long v = Long.parseLong(s.trim(), radices[idx]);
                        for (int j = 0; j < 4; j++) {
                            if (j != idx) fields[j].setText(Long.toString(v, radices[j]).toUpperCase(Locale.US));
                        }
                    }
                } catch (Exception ignored) {}
                lock[0] = false;
            }));
        }
        body.addView(c);
        return null;
    }

    // 4. Tip / Discount / Loan EMI Calculator
    static View financeCalc(MainActivity a, LinearLayout body) {
        // Tip & Split
        LinearLayout c1 = MainActivity.card(a);
        c1.addView(MainActivity.tv(a, "Tip & Split Bill", 16, MainActivity.ACCENT, true));
        EditText bill = numInput(a, "Bill amount");
        EditText tipP = numInput(a, "Tip % (e.g. 15)");
        EditText ppl = numInput(a, "People (e.g. 1)");
        TextView tipOut = MainActivity.mono(a, "—", 14, MainActivity.TEXT);
        c1.addView(bill); c1.addView(tipP); c1.addView(ppl); c1.addView(tipOut);
        Runnable r1 = () -> {
            double b = parseD(bill, 0), t = parseD(tipP, 0), p = Math.max(1, parseD(ppl, 1));
            double tip = b * t / 100.0, tot = b + tip;
            tipOut.setText(String.format(Locale.US, "Tip: %.2f | Total: %.2f | Each: %.2f", tip, tot, tot / p));
        };
        for (EditText e : new EditText[]{bill, tipP, ppl}) e.addTextChangedListener(new MainActivity.SimpleWatcher(s -> r1.run()));
        body.addView(c1);

        // Discount
        LinearLayout c2 = MainActivity.card(a);
        c2.addView(MainActivity.tv(a, "Discount", 16, MainActivity.ACCENT, true));
        EditText price = numInput(a, "Original price");
        EditText off = numInput(a, "Discount %");
        TextView discOut = MainActivity.mono(a, "—", 14, MainActivity.TEXT);
        c2.addView(price); c2.addView(off); c2.addView(discOut);
        Runnable r2 = () -> {
            double p = parseD(price, 0), d = parseD(off, 0), save = p * d / 100.0;
            discOut.setText(String.format(Locale.US, "Save: %.2f | Final: %.2f", save, p - save));
        };
        for (EditText e : new EditText[]{price, off}) e.addTextChangedListener(new MainActivity.SimpleWatcher(s -> r2.run()));
        body.addView(c2);

        // Loan EMI
        LinearLayout c3 = MainActivity.card(a);
        c3.addView(MainActivity.tv(a, "Loan / EMI", 16, MainActivity.ACCENT, true));
        EditText prin = numInput(a, "Principal");
        EditText rate = numInput(a, "Annual interest %");
        EditText months = numInput(a, "Months");
        TextView loanOut = MainActivity.mono(a, "—", 14, MainActivity.TEXT);
        c3.addView(prin); c3.addView(rate); c3.addView(months); c3.addView(loanOut);
        Runnable r3 = () -> {
            double P = parseD(prin, 0), rm = parseD(rate, 0) / 1200.0, n = Math.max(1, parseD(months, 12));
            double emi = rm == 0 ? P / n : P * rm * Math.pow(1 + rm, n) / (Math.pow(1 + rm, n) - 1);
            loanOut.setText(String.format(Locale.US, "Monthly: %.2f | Total: %.2f | Interest: %.2f", emi, emi * n, emi * n - P));
        };
        for (EditText e : new EditText[]{prin, rate, months}) e.addTextChangedListener(new MainActivity.SimpleWatcher(s -> r3.run()));
        body.addView(c3);
        return null;
    }

    // 5. BMI & Age Calculator
    static View healthCalc(MainActivity a, LinearLayout body) {
        LinearLayout c1 = MainActivity.card(a);
        c1.addView(MainActivity.tv(a, "BMI Calculator", 16, MainActivity.ACCENT, true));
        EditText wt = numInput(a, "Weight (kg)");
        EditText ht = numInput(a, "Height (cm)");
        TextView out = MainActivity.mono(a, "—", 15, MainActivity.TEXT);
        c1.addView(wt); c1.addView(ht); c1.addView(out);
        Runnable rb = () -> {
            double w = parseD(wt, 0), h = parseD(ht, 0) / 100.0;
            if (w <= 0 || h <= 0) { out.setText("—"); return; }
            double bmi = w / (h * h);
            String cat = bmi < 18.5 ? "Underweight" : bmi < 25 ? "Normal" : bmi < 30 ? "Overweight" : "Obese";
            out.setText(String.format(Locale.US, "BMI: %.1f (%s)", bmi, cat));
        };
        wt.addTextChangedListener(new MainActivity.SimpleWatcher(s -> rb.run()));
        ht.addTextChangedListener(new MainActivity.SimpleWatcher(s -> rb.run()));
        body.addView(c1);

        LinearLayout c2 = MainActivity.card(a);
        c2.addView(MainActivity.tv(a, "Age & Date Difference", 16, MainActivity.ACCENT, true));
        EditText dob = MainActivity.input(a, "YYYY-MM-DD");
        Button calc = MainActivity.btn(a, "Calculate", MainActivity.ACCENT, MainActivity.BG);
        TextView aout = MainActivity.mono(a, "—", 15, MainActivity.TEXT);
        calc.setOnClickListener(v -> {
            try {
                String[] p = dob.getText().toString().trim().split("-");
                Calendar b = Calendar.getInstance();
                b.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 0, 0, 0);
                Calendar n = Calendar.getInstance();
                long days = Math.abs(n.getTimeInMillis() - b.getTimeInMillis()) / 86400000L;
                int yrs = n.get(Calendar.YEAR) - b.get(Calendar.YEAR);
                if (n.get(Calendar.DAY_OF_YEAR) < b.get(Calendar.DAY_OF_YEAR)) yrs--;
                aout.setText(String.format(Locale.US, "Years: %d | Total days: %d", Math.abs(yrs), days));
            } catch (Exception e) { aout.setText("Use YYYY-MM-DD"); }
        });
        c2.addView(dob); c2.addView(calc); c2.addView(aout);
        body.addView(c2);
        return null;
    }

    // 6. Random / Coin / Dice
    static View randomTool(MainActivity a, LinearLayout body) {
        Random rnd = new Random();
        LinearLayout c = MainActivity.card(a);
        TextView big = MainActivity.mono(a, "?", 44, MainActivity.ACCENT);
        big.setGravity(Gravity.CENTER);
        c.addView(big);

        LinearLayout r = MainActivity.row(a, 8);
        Button coin = MainActivity.btn(a, "Coin Flip", MainActivity.CARD2, MainActivity.TEXT);
        Button d6 = MainActivity.btn(a, "D6", MainActivity.CARD2, MainActivity.TEXT);
        Button d20 = MainActivity.btn(a, "D20", MainActivity.CARD2, MainActivity.TEXT);
        coin.setOnClickListener(v -> big.setText(rnd.nextBoolean() ? "HEADS" : "TAILS"));
        d6.setOnClickListener(v -> big.setText("⚀⚁⚂⚃⚄⚅".charAt(rnd.nextInt(6)) + " " + (1 + rnd.nextInt(6))));
        d20.setOnClickListener(v -> big.setText("D20: " + (1 + rnd.nextInt(20))));
        r.addView(coin, MainActivity.weight(1));
        r.addView(d6, MainActivity.weight(1));
        r.addView(d20, MainActivity.weight(1));
        c.addView(r);

        LinearLayout r2 = MainActivity.row(a, 8);
        EditText mn = numInput(a, "Min"); mn.setText("1");
        EditText mx = numInput(a, "Max"); mx.setText("100");
        Button gen = MainActivity.btn(a, "Pick", MainActivity.ACCENT, MainActivity.BG);
        gen.setOnClickListener(v -> {
            int lo = (int) parseD(mn, 1), hi = (int) parseD(mx, 100);
            if (hi < lo) { int t = lo; lo = hi; hi = t; }
            big.setText(String.valueOf(lo + rnd.nextInt(hi - lo + 1)));
        });
        r2.addView(mn, MainActivity.weight(1));
        r2.addView(mx, MainActivity.weight(1));
        r2.addView(gen, MainActivity.weight(1));
        c.addView(r2);
        body.addView(c);
        return null;
    }

    private static EditText numInput(MainActivity a, String hint) {
        EditText e = MainActivity.input(a, hint);
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        return e;
    }

    private static double parseD(EditText e, double def) {
        try { return Double.parseDouble(e.getText().toString().trim()); } catch (Exception ex) { return def; }
    }
}
