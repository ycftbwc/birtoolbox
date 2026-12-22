package com.birtoolbox;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.TimePicker;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

class ToolsTime {
    private static final String[] ZONES = {
        "UTC", "Europe/Istanbul", "Europe/London", "Europe/Berlin",
        "America/New_York", "America/Los_Angeles", "Asia/Tokyo", "Asia/Dubai", "Australia/Sydney"
    };

    // 1. World Clock
    static View worldClock(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        TextView local = MainActivity.mono(a, "", 28, MainActivity.ACCENT);
        local.setGravity(Gravity.CENTER);
        c.addView(local);
        TextView[] rows = new TextView[ZONES.length];
        for (int i = 0; i < ZONES.length; i++) {
            rows[i] = MainActivity.mono(a, "", 15, MainActivity.TEXT);
            rows[i].setPadding(0, a.dp(4), 0, a.dp(4));
            c.addView(rows[i]);
        }
        body.addView(c);

        Handler h = new Handler(Looper.getMainLooper());
        SimpleDateFormat lf = new SimpleDateFormat("HH:mm:ss  EEE dd MMM", Locale.US);
        Runnable tick = new Runnable() {
            public void run() {
                Date now = new Date();
                local.setText(lf.format(now));
                for (int i = 0; i < ZONES.length; i++) {
                    SimpleDateFormat f = new SimpleDateFormat("HH:mm:ss (z)", Locale.US);
                    f.setTimeZone(TimeZone.getTimeZone(ZONES[i]));
                    String label = ZONES[i].contains("/") ? ZONES[i].split("/")[1].replace("_", " ") : ZONES[i];
                    rows[i].setText(String.format(Locale.US, "%-14s %s", label, f.format(now)));
                }
                h.postDelayed(this, 1000);
            }
        };
        tick.run();
        a.setExitHook(() -> h.removeCallbacksAndMessages(null));
        return null;
    }

    // 2. Alarms
    static View alarms(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        TimePicker tp = new TimePicker(a);
        tp.setIs24HourView(true);
        c.addView(tp);
        EditText labelEt = MainActivity.input(a, "Alarm label");
        c.addView(labelEt);
        Button set = MainActivity.btn(a, "Set Alarm", MainActivity.ACCENT, MainActivity.BG);
        TextView status = MainActivity.mono(a, a.prefs("alarm").getString("last", "No active alarm"), 14, MainActivity.MUTED);
        Button cancel = MainActivity.btn(a, "Cancel Last", MainActivity.DANGER, MainActivity.TEXT);

        set.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33) a.needPerm("android.permission.POST_NOTIFICATIONS", 10);
            int hr = tp.getHour(), min = tp.getMinute();
            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.set(java.util.Calendar.HOUR_OF_DAY, hr);
            cal.set(java.util.Calendar.MINUTE, min);
            cal.set(java.util.Calendar.SECOND, 0);
            if (cal.getTimeInMillis() <= System.currentTimeMillis()) cal.add(java.util.Calendar.DAY_OF_YEAR, 1);

            Intent i = new Intent(a, AlarmReceiver.class);
            i.putExtra("msg", labelEt.getText().toString().trim().isEmpty() ? "Alarm" : labelEt.getText().toString().trim());
            PendingIntent pi = PendingIntent.getBroadcast(a, 101, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am = (AlarmManager) a.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);

            String s = String.format(Locale.US, "Set for %02d:%02d — %s", hr, min, i.getStringExtra("msg"));
            a.prefs("alarm").edit().putString("last", s).apply();
            status.setText(s);
            a.toast("Alarm scheduled");
        });
        cancel.setOnClickListener(v -> {
            PendingIntent pi = PendingIntent.getBroadcast(a, 101, new Intent(a, AlarmReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am = (AlarmManager) a.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(pi);
            a.prefs("alarm").edit().putString("last", "No active alarm").apply();
            status.setText("No active alarm");
        });
        c.addView(set); c.addView(cancel); c.addView(status);
        body.addView(c);
        return null;
    }

    public static class AlarmReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context c, Intent i) {
            String msg = i.getStringExtra("msg");
            if (msg == null) msg = "Alarm!";
            try {
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                if (Build.VERSION.SDK_INT >= 26) {
                    nm.createNotificationChannel(new NotificationChannel("bt_alarm", "Alarms", NotificationManager.IMPORTANCE_HIGH));
                }
                Notification n = new Notification.Builder(c, "bt_alarm")
                    .setContentTitle("BirToolbox Alarm")
                    .setContentText(msg)
                    .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setAutoCancel(true)
                    .build();
                nm.notify(101, n);
            } catch (Exception ignored) {}
            try {
                Ringtone r = RingtoneManager.getRingtone(c, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
                if (r != null) r.play();
                Vibrator v = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null) v.vibrate(VibrationEffect.createOneShot(1200, VibrationEffect.DEFAULT_AMPLITUDE));
            } catch (Exception ignored) {}
        }
    }

    // 3. Stopwatch with laps
    static View stopwatch(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        TextView disp = MainActivity.mono(a, "00:00.00", 42, MainActivity.ACCENT);
        disp.setGravity(Gravity.CENTER);
        c.addView(disp);
        LinearLayout r = MainActivity.row(a, 8);
        Button start = MainActivity.btn(a, "Start", MainActivity.ACCENT2, MainActivity.BG);
        Button lap = MainActivity.btn(a, "Lap", MainActivity.CARD2, MainActivity.TEXT);
        Button reset = MainActivity.btn(a, "Reset", MainActivity.DANGER, MainActivity.TEXT);
        r.addView(start, MainActivity.weight(1));
        r.addView(lap, MainActivity.weight(1));
        r.addView(reset, MainActivity.weight(1));
        c.addView(r);
        TextView laps = MainActivity.mono(a, "", 14, MainActivity.MUTED);
        c.addView(laps);
        body.addView(c);

        final boolean[] running = {false};
        final long[] base = {0}, elapsed = {0};
        final int[] lapNum = {0};
        Handler h = new Handler(Looper.getMainLooper());
        Runnable tick = new Runnable() {
            public void run() {
                if (!running[0]) return;
                long ms = elapsed[0] + (SystemClock.elapsedRealtime() - base[0]);
                disp.setText(fmt(ms));
                h.postDelayed(this, 33);
            }
        };
        start.setOnClickListener(v -> {
            if (!running[0]) {
                running[0] = true;
                base[0] = SystemClock.elapsedRealtime();
                start.setText("Pause");
                start.setBackground(MainActivity.roundRect(MainActivity.WARN, 10));
                tick.run();
            } else {
                running[0] = false;
                elapsed[0] += SystemClock.elapsedRealtime() - base[0];
                start.setText("Resume");
                start.setBackground(MainActivity.roundRect(MainActivity.ACCENT2, 10));
            }
        });
        lap.setOnClickListener(v -> {
            long ms = running[0] ? elapsed[0] + (SystemClock.elapsedRealtime() - base[0]) : elapsed[0];
            lapNum[0]++;
            laps.setText("#" + lapNum[0] + "  " + fmt(ms) + "\n" + laps.getText());
        });
        reset.setOnClickListener(v -> {
            running[0] = false; elapsed[0] = 0; lapNum[0] = 0;
            disp.setText("00:00.00"); laps.setText("");
            start.setText("Start");
            start.setBackground(MainActivity.roundRect(MainActivity.ACCENT2, 10));
        });
        a.setExitHook(() -> { running[0] = false; h.removeCallbacksAndMessages(null); });
        return null;
    }

    // 4. Countdown Timer & Pomodoro presets
    static View timer(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        TextView disp = MainActivity.mono(a, "05:00", 46, MainActivity.ACCENT);
        disp.setGravity(Gravity.CENTER);
        c.addView(disp);

        LinearLayout presets = MainActivity.row(a, 6);
        final long[] remain = {300_000};
        final boolean[] running = {false};
        final long[] endAt = {0};
        for (int min : new int[]{1, 5, 15, 25}) {
            Button p = MainActivity.btn(a, min + "m", MainActivity.CARD2, MainActivity.TEXT);
            p.setOnClickListener(v -> {
                running[0] = false;
                remain[0] = min * 60_000L;
                disp.setText(fmtSec(remain[0]));
            });
            presets.addView(p, MainActivity.weight(1));
        }
        c.addView(presets);

        EditText custom = MainActivity.input(a, "Custom seconds");
        custom.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        c.addView(custom);

        LinearLayout ctrl = MainActivity.row(a, 8);
        Button start = MainActivity.btn(a, "Start", MainActivity.ACCENT2, MainActivity.BG);
        Button stop = MainActivity.btn(a, "Stop", MainActivity.DANGER, MainActivity.TEXT);
        ctrl.addView(start, MainActivity.weight(1));
        ctrl.addView(stop, MainActivity.weight(1));
        c.addView(ctrl);
        body.addView(c);

        Handler h = new Handler(Looper.getMainLooper());
        Runnable tick = new Runnable() {
            public void run() {
                if (!running[0]) return;
                long left = endAt[0] - SystemClock.elapsedRealtime();
                if (left <= 0) {
                    running[0] = false; remain[0] = 0;
                    disp.setText("00:00");
                    a.toast("Timer done!");
                    Vibrator v = (Vibrator) a.getSystemService(Context.VIBRATOR_SERVICE);
                    if (v != null) v.vibrate(VibrationEffect.createOneShot(900, VibrationEffect.DEFAULT_AMPLITUDE));
                    return;
                }
                remain[0] = left;
                disp.setText(fmtSec(left));
                h.postDelayed(this, 200);
            }
        };
        start.setOnClickListener(v -> {
            String cs = custom.getText().toString().trim();
            if (!cs.isEmpty() && !running[0]) {
                try { remain[0] = Long.parseLong(cs) * 1000L; custom.setText(""); } catch (Exception ignored) {}
            }
            if (remain[0] <= 0) return;
            running[0] = true;
            endAt[0] = SystemClock.elapsedRealtime() + remain[0];
            tick.run();
        });
        stop.setOnClickListener(v -> running[0] = false);
        a.setExitHook(() -> { running[0] = false; h.removeCallbacksAndMessages(null); });
        return null;
    }

    // 5. Offline Calendar + Day Events
    static View calendar(MainActivity a, LinearLayout body) {
        LinearLayout c = MainActivity.card(a);
        CalendarView cv = new CalendarView(a);
        c.addView(cv);
        final String[] key = {new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date())};
        TextView hdr = MainActivity.tv(a, "Notes for " + key[0], 14, MainActivity.ACCENT, true);
        EditText ev = MainActivity.input(a, "Add event / reminder for selected date…");
        ev.setMinLines(3);
        ev.setText(a.prefs("cal").getString(key[0], ""));
        Button save = MainActivity.btn(a, "Save Date Note", MainActivity.ACCENT, MainActivity.BG);
        cv.setOnDateChangeListener((view, y, m, d) -> {
            key[0] = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
            hdr.setText("Notes for " + key[0]);
            ev.setText(a.prefs("cal").getString(key[0], ""));
        });
        save.setOnClickListener(v -> {
            a.prefs("cal").edit().putString(key[0], ev.getText().toString()).apply();
            a.toast("Saved " + key[0]);
        });
        c.addView(hdr); c.addView(ev); c.addView(save);
        body.addView(c);
        return null;
    }

    private static String fmt(long ms) {
        long s = ms / 1000, cs = (ms % 1000) / 10;
        return String.format(Locale.US, "%02d:%02d.%02d", s / 60, s % 60, cs);
    }

    private static String fmtSec(long ms) {
        long s = (ms + 999) / 1000;
        return String.format(Locale.US, "%02d:%02d", s / 60, s % 60);
    }
}
