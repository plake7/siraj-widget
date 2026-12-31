package com.siraj.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.widget.RemoteViews;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

public class PrayerWidget extends AppWidgetProvider {
    private static final double LAT = 35.6892, LON = 51.389;
    private static final int FAJR_MIN = 40, ASR_MIN = 10;
    private static final TimeZone TEHRAN = TimeZone.getTimeZone("Asia/Tehran");
    private static final String[] WD = {"یکشنبه", "دوشنبه", "سه\u200cشنبه", "چهارشنبه", "پنجشنبه", "جمعه", "شنبه"};
    private static final String[] NAMES = {"🌅 صبح", "☀️ ظهر", "🌤 عصر", "🌇 مغرب", "🌙 عشا"};
    private static final int[] ROW = {R.id.r1, R.id.r2, R.id.r3, R.id.r4, R.id.r5};
    private static final int[] NM = {R.id.n1, R.id.n2, R.id.n3, R.id.n4, R.id.n5};
    private static final int[] TA = {R.id.a1, R.id.a2, R.id.a3, R.id.a4, R.id.a5};
    private static final int[] TB = {R.id.b1, R.id.b2, R.id.b3, R.id.b4, R.id.b5};

    private static final class Win {
        final double a, b; final String lab; final int w, off, dow; final boolean night;
        Win(double a, double b, String lab, int w, int off, int dow, boolean night) {
            this.a = a; this.b = b; this.lab = lab; this.w = w; this.off = off; this.dow = dow; this.night = night;
        }
    }

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        AlertReceiver.schedule(ctx);
        for (int id : ids) {
            mgr.updateAppWidget(id, build(ctx));
        }
    }

    private static PrayerCalc.Times day(int off) {
        Calendar c = Calendar.getInstance(TEHRAN);
        c.add(Calendar.DAY_OF_MONTH, off);
        return PrayerCalc.compute(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH), LAT, LON, FAJR_MIN, ASR_MIN);
    }

    static double[][] rowsFor(int off) {
        PrayerCalc.Times t = day(off);
        if (t == null) return null;
        double ext = Math.max(t.sunset + (t.nextRise - t.sunset) / 4, t.isha);
        return new double[][]{
            {t.fajr, t.fajrEnd, t.fajrEnd, t.sunrise},
            {t.z1, t.z2, t.z2, t.zuhrEnd},
            {t.z2, t.a2, t.a2, t.maghrib},
            {t.maghrib, t.isha, t.isha, ext},
            {t.isha, t.third1, t.third1, t.midnight}};
    }

    private static String fa(String s) {
        StringBuilder sb = new StringBuilder();
        for (char ch : s.toCharArray()) sb.append(ch >= '0' && ch <= '9' ? (char) ('۰' + (ch - '0')) : ch);
        return sb.toString();
    }

    private static String tm(double jd) { return fa(PrayerCalc.hhmm(jd)); }

    private static String rng(double a, double b) { return "\u2066" + tm(a) + "–" + tm(b) + "\u2069"; }

    private static String[] nextDua(double now) {
        PrayerCalc.Times[] d = new PrayerCalc.Times[11];
        for (int i = 0; i < d.length; i++) d[i] = day(i - 1);
        List<Win> ws = new ArrayList<>();
        for (int i = 0; i + 1 < d.length; i++) {
            PrayerCalc.Times e = d[i], nx = d[i + 1];
            if (e == null || nx == null) continue;
            int off = i - 1;
            Calendar c = Calendar.getInstance(TEHRAN);
            c.add(Calendar.DAY_OF_MONTH, off);
            int dow = c.get(Calendar.DAY_OF_WEEK);
            double night = nx.fajr - e.maghrib;
            ws.add(new Win(e.maghrib + night * 2 / 3, nx.fajr, "ثلث آخر شب", 3, off, dow, true));
            ws.add(new Win(e.fajr, e.sunrise, "بین\u200cالطلوعین", 2, off, dow, false));
            ws.add(new Win(e.zuhr, e.zuhr + 1.0 / 24, "ساعت پس از زوال", 2, off, dow, false));
            if (dow == Calendar.FRIDAY)
                ws.add(new Win(e.sunset - (e.sunset - e.sunrise) / 12, e.sunset, "ساعت آخر روز جمعه", 3, off, dow, false));
            if (dow == Calendar.THURSDAY)
                ws.add(new Win(e.maghrib, nx.fajr, "شب جمعه", 2, off, dow, true));
        }
        Win best = null;
        for (Win w : ws) if (w.a <= now && now < w.b && (best == null || w.w > best.w)) best = w;
        boolean cur = best != null;
        if (!cur) for (Win w : ws) if (w.a > now && (best == null || w.a < best.a)) best = w;
        if (best == null) return new String[]{"🤲 نزدیک\u200cترین وقت استجابت دعا", "—", ""};
        if (cur) return new String[]{"🤲 اکنون وقت استجابت دعاست", best.lab, "تا ساعت " + tm(best.b)};
        String when;
        if (best.night) when = best.off == 0 ? "امشب" : best.off == 1 ? "فردا شب" : WD[best.dow - 1] + " شب";
        else when = best.off == 0 ? "امروز" : best.off == 1 ? "فردا" : WD[best.dow - 1];
        return new String[]{"🤲 نزدیک\u200cترین وقت استجابت دعا", best.lab, when + " · " + rng(best.a, best.b)};
    }

    private RemoteViews build(Context ctx) {
        double now = System.currentTimeMillis() / 86400000.0 + 2440587.5;
        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_prayer);
        PrayerCalc.Times t = day(0);
        if (t == null) {
            v.setTextViewText(R.id.title, "محاسبه ممکن نشد");
        } else {
            double ext = Math.max(t.sunset + (t.nextRise - t.sunset) / 4, t.isha);
            double[][] rows = {
                {t.fajr, t.fajrEnd, t.fajrEnd, t.sunrise},
                {t.z1, t.z2, t.z2, t.zuhrEnd},
                {t.z2, t.a2, t.a2, t.maghrib},
                {t.maghrib, t.isha, t.isha, ext},
                {t.isha, t.third1, t.third1, t.midnight}};
            for (int i = 0; i < 5; i++) {
                double[] r = rows[i];
                boolean hasB = r[3] - r[2] > 1.0 / 1440;
                boolean curA = now >= r[0] && now < r[1];
                boolean curB = hasB && now >= r[2] && now < r[3];
                v.setTextViewText(NM[i], NAMES[i]);
                v.setTextViewText(TA[i], rng(r[0], r[1]));
                v.setTextViewText(TB[i], hasB ? rng(r[2], r[3]) : "—");
                v.setTextColor(TA[i], curA ? Color.WHITE : Color.parseColor("#6EE7B7"));
                v.setTextColor(TB[i], curB ? Color.WHITE : Color.parseColor("#FBBF6A"));
                v.setInt(ROW[i], "setBackgroundResource",
                        (curA || curB) ? R.drawable.widget_row_cur : R.drawable.widget_row);
                if (i == 3) {
                    v.setTextColor(TA[i], Color.WHITE);
                    v.setTextColor(TB[i], Color.parseColor("#2B1A00"));
                    v.setInt(ROW[i], "setBackgroundResource", R.drawable.widget_row);
                    v.setInt(R.id.bar4, "setBackgroundResource",
                            (curA || curB) ? R.drawable.widget_row_mg_cur : R.drawable.widget_row_mg);
                }
            }
        }
        String[] du = nextDua(now);
        v.setTextViewText(R.id.dua_label, du[0]);
        v.setTextViewText(R.id.dua_name, du[1]);
        v.setTextViewText(R.id.dua_time, du[2]);
        Intent open = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
        if (open != null) {
            PendingIntent pi = PendingIntent.getActivity(ctx, 0, open,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            v.setOnClickPendingIntent(R.id.root, pi);
        }
        v.setOnClickPendingIntent(R.id.title, PendingIntent.getActivity(ctx, 1,
                new Intent(ctx, SettingsActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        return v;
    }
}
