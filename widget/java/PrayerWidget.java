package com.siraj.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.util.Calendar;
import java.util.TimeZone;

public class PrayerWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) {
            mgr.updateAppWidget(id, build(ctx));
        }
    }

    private RemoteViews build(Context ctx) {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Tehran"));
        PrayerCalc.Times t = PrayerCalc.compute(
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
                35.6892, 51.389, 30, 10);
        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_prayer);
        if (t == null) {
            v.setTextViewText(R.id.fajr, "محاسبه ممکن نشد");
        } else {
            v.setTextViewText(R.id.fajr, "صبح  " + PrayerCalc.hhmm(t.fajr));
            v.setTextViewText(R.id.sunrise, "طلوع  " + PrayerCalc.hhmm(t.sunrise));
            v.setTextViewText(R.id.zuhr, "ظهر  " + PrayerCalc.hhmm(t.zuhr));
            v.setTextViewText(R.id.maghrib, "مغرب  " + PrayerCalc.hhmm(t.maghrib));
            v.setTextViewText(R.id.isha, "عشا  " + PrayerCalc.hhmm(t.isha));
            v.setTextViewText(R.id.midnight, "نیمه\u200cشب  " + PrayerCalc.hhmm(t.midnight));
        }
        Intent open = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
        if (open != null) {
            PendingIntent pi = PendingIntent.getActivity(ctx, 0, open,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            v.setOnClickPendingIntent(R.id.root, pi);
        }
        return v;
    }
}
