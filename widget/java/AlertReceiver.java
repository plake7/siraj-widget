package com.siraj.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AlertReceiver extends BroadcastReceiver {
    static final String ACT = "com.siraj.app.ALERT";
    static final String CH = "siraj_alerts";
    static final String[] NM = {"صبح", "ظهر", "عصر", "مغرب", "عشا"};
    static final String AZ = "com.siraj.app.AZAN";
    static final long LEAD = 5 * 60 * 1000L;

    @Override
    public void onReceive(Context c, Intent in) {
        String a = in.getAction();
        if (a == null) return;
        if (AZ.equals(a)) {
            int idx = in.getIntExtra("idx", 0);
            if (c.getSharedPreferences("siraj", 0).getBoolean("azan" + idx, false)) showAzan(c, idx, in.getIntExtra("nid", 2));
            schedule(c);
            return;
        }
        if (ACT.equals(a)) show(c, in.getStringExtra("text"), in.getIntExtra("nid", 1));
        if (ACT.equals(a) || Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) schedule(c);
    }

    static void show(Context c, String text, int nid) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CH, "هشدار پایان وقت نماز", NotificationManager.IMPORTANCE_HIGH);
            ch.enableVibration(true);
            ch.setVibrationPattern(new long[]{0, 500, 250, 500, 250, 500});
            nm.createNotificationChannel(ch);
            b = new Notification.Builder(c, CH);
        } else {
            b = new Notification.Builder(c);
            b.setDefaults(Notification.DEFAULT_ALL);
            b.setPriority(Notification.PRIORITY_HIGH);
        }
        b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("هشدار نماز").setContentText(text).setAutoCancel(true);
        Intent open = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (open != null) b.setContentIntent(PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        nm.notify(nid, b.build());
    }

    static void arm(AlarmManager am, boolean exact, long t, PendingIntent pi) {
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
        } catch (SecurityException ex) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
        }
    }

    static void showAzan(Context c, int idx, int nid) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        android.net.Uri snd = null;
        int rid = c.getResources().getIdentifier("azan", "raw", c.getPackageName());
        if (rid != 0) snd = android.net.Uri.parse("android.resource://" + c.getPackageName() + "/" + rid);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel("siraj_azan", "اذان", NotificationManager.IMPORTANCE_HIGH);
            ch.enableVibration(true);
            ch.setVibrationPattern(new long[]{0, 500, 250, 500});
            if (snd != null) ch.setSound(snd, new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).build());
            nm.createNotificationChannel(ch);
            b = new Notification.Builder(c, "siraj_azan");
        } else {
            b = new Notification.Builder(c);
            b.setDefaults(Notification.DEFAULT_VIBRATE);
            if (snd != null) b.setSound(snd);
            b.setPriority(Notification.PRIORITY_HIGH);
        }
        b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("اذان").setContentText("وقت نماز " + NM[idx] + " فرا رسید").setAutoCancel(true);
        Intent open = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (open != null) b.setContentIntent(PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        nm.notify(nid, b.build());
    }

    static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        long now = System.currentTimeMillis();
        boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        for (int off = 0; off <= 1; off++) {
            double[][] rows = PrayerWidget.rowsFor(off);
            if (rows == null) continue;
            for (int i = 0; i < 5; i++) {
                long st = (long) ((rows[i][0] - 2440587.5) * 86400000.0);
                if (st > now) {
                    int c2 = -(int) (st / 60000L);
                    Intent az = new Intent(c, AlertReceiver.class).setAction(AZ).putExtra("idx", i).putExtra("nid", c2);
                    arm(am, exact, st, PendingIntent.getBroadcast(c, c2, az, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
                }
                for (int k = 0; k < 2; k++) {
                    double s = rows[i][k * 2], e = rows[i][k * 2 + 1];
                    if (k == 1 && e - s <= 1.0 / 1440) continue;
                    long trig = (long) ((e - 2440587.5) * 86400000.0) - LEAD;
                    if (trig <= now) continue;
                    String text = "۵ دقیقه به پایان وقت " + (k == 0 ? "اول" : "دوم") + " نماز " + NM[i] + " مانده است";
                    int code = (int) (trig / 60000L);
                    Intent it = new Intent(c, AlertReceiver.class).setAction(ACT).putExtra("text", text).putExtra("nid", code);
                    PendingIntent pi = PendingIntent.getBroadcast(c, code, it, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
                    try {
                        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trig, pi);
                        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trig, pi);
                    } catch (SecurityException ex) {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trig, pi);
                    }
                }
            }
        }
    }
}
