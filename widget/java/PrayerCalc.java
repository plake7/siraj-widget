package com.siraj.app;

import java.util.ArrayList;
import java.util.List;

/** پورت جاوا از اوقات شرعی سراج ۵ (طلوع/غروب -0.833، فجر -16، مغرب -4، عشا -14). */
public final class PrayerCalc {
    private PrayerCalc() {}

    public static final double TZ = 3.5;
    private static final double D2R = Math.PI / 180.0;
    private static final double R2D = 180.0 / Math.PI;

    public static final class Times {
        public double fajr, fajrEnd, sunrise, zuhr, z1, z2, a2, zuhrEnd;
        public double sunset, maghrib, isha, third1, midnight, nextRise, nextFajr;
    }

    private static final class Cross {
        final double jd; final boolean rising;
        Cross(double jd, boolean rising) { this.jd = jd; this.rising = rising; }
    }

    private static double r360(double x) { return x - 360.0 * Math.floor(x / 360.0); }
    private static double sd(double d) { return Math.sin(d * D2R); }
    private static double cd(double d) { return Math.cos(d * D2R); }

    static double jdUtc(int y0, int m0, int d, double h) {
        int y = y0, m = m0;
        if (m <= 2) { y -= 1; m += 12; }
        int a = y / 100;
        int b = 2 - a + a / 4;
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + b - 1524.5 + h / 24.0;
    }

    private static double gmst(double jd) {
        double t = (jd - 2451545.0) / 36525.0;
        return r360(280.46061837 + 360.98564736629 * (jd - 2451545.0)
                + 0.000387933 * t * t - t * t * t / 38710000.0);
    }

    private static double obliquity(double dd) {
        double t = dd / 36525.0;
        return 23.43929111 - (46.815 + (0.00059 - 0.001813 * t) * t) * t / 3600.0;
    }

    private static double sunLon(double dd) {
        double g = r360(357.528 + 0.9856003 * dd);
        double l = r360(280.461 + 0.9856474 * dd);
        return r360(l + 1.915 * sd(g) + 0.02 * sd(2 * g));
    }

    static double altitude(double jd, double lat, double lon) {
        double dd = jd - 2451545.0;
        double e = obliquity(dd);
        double l = sunLon(dd);
        double dec = Math.asin(sd(e) * sd(l)) * R2D;
        double ra = r360(Math.atan2(cd(e) * sd(l), cd(l)) * R2D);
        double h = r360(gmst(jd) + lon - ra);
        return Math.asin(sd(lat) * sd(dec) + cd(lat) * cd(dec) * cd(h)) * R2D;
    }

    private static List<Cross> crossings(double target, double from, double to, double lat, double lon) {
        List<Cross> out = new ArrayList<>();
        double step = 10.0 / 1440.0;
        double pj = from;
        double pv = altitude(pj, lat, lon) - target;
        for (double j = from + step; j <= to; j += step) {
            double v = altitude(j, lat, lon) - target;
            if (pv * v < 0) {
                double a = pj, b = j;
                for (int i = 0; i < 45; i++) {
                    double m = (a + b) / 2;
                    double fa = altitude(a, lat, lon) - target;
                    double fm = altitude(m, lat, lon) - target;
                    if (fa * fm <= 0) b = m; else a = m;
                }
                out.add(new Cross((a + b) / 2, v > pv));
            }
            pj = j; pv = v;
        }
        return out;
    }

    private static Cross lastRising(List<Cross> l, double before) {
        Cross r = null;
        for (Cross c : l) if (c.rising && c.jd < before) r = c;
        return r;
    }

    private static Cross firstSetting(List<Cross> l, double after) {
        for (Cross c : l) if (!c.rising && c.jd > after) return c;
        return null;
    }

    private static Cross firstRising(List<Cross> l) {
        for (Cross c : l) if (c.rising) return c;
        return null;
    }

    private static double at(int k7, double cotN, double tr, double sunset, double maghrib, double lat, double lon) {
        if (k7 <= 0) return tr;
        double target = cotN + k7 / 7.0;
        double al = Math.atan(1.0 / target) * R2D;
        List<Cross> cs = crossings(al, tr, sunset, lat, lon);
        for (Cross c : cs) if (!c.rising) return Math.min(c.jd, maghrib);
        return maghrib;
    }

    /** y/m/d میلادی؛ در صورت ناممکن بودن محاسبه null برمی‌گرداند. */
    public static Times compute(int y, int m, int d, double lat, double lon, int fajrBeforeMin, int asrMin) {
        double noon = jdUtc(y, m, d, 12.0) - TZ / 24.0;
        List<Cross> hz = crossings(-0.833, noon - 1, noon + 1, lat, lon);
        Cross cSunrise = lastRising(hz, noon);
        Cross cSunset = firstSetting(hz, noon);
        if (cSunrise == null || cSunset == null) return null;
        double sunrise = cSunrise.jd, sunset = cSunset.jd;

        Cross cFajr = lastRising(crossings(-16.0, noon - 1, noon + 1, lat, lon), sunrise);
        Cross cMaghrib = firstSetting(crossings(-4.0, noon, noon + 1, lat, lon), sunset);
        Cross cNext = firstRising(crossings(-16.0, sunset, sunset + 1, lat, lon));
        if (cFajr == null || cMaghrib == null || cNext == null) return null;
        Cross cIsha = firstSetting(crossings(-14.0, noon, noon + 1, lat, lon), sunset);
        double fajr = cFajr.jd, maghrib = cMaghrib.jd, nextDawn = cNext.jd;
        double isha = cIsha != null ? cIsha.jd : maghrib;

        Cross cNR = firstRising(crossings(-0.833, sunset, sunset + 1, lat, lon));
        double nightEnd = cNR != null ? cNR.jd : nextDawn;
        double mid = sunset + (nightEnd - sunset) / 2;
        double approx = (sunrise + sunset) / 2;
        double best = approx, ba = -99.0;
        for (int k = -60; k <= 60; k++) {
            double j = approx + k / 1440.0;
            double a = altitude(j, lat, lon);
            if (a > ba) { ba = a; best = j; }
        }
        double c0 = best;
        for (int k = -20; k <= 20; k++) {
            double j = c0 + k / 14400.0;
            double a = altitude(j, lat, lon);
            if (a > ba) { ba = a; best = j; }
        }
        double tr = best;
        if (ba <= 0.5) return null;
        double cotN = 1.0 / Math.tan(ba * D2R);

        double z1 = at(0, cotN, tr, sunset, maghrib, lat, lon);
        double z2 = Math.max(z1, at(4, cotN, tr, sunset, maghrib, lat, lon));
        double a2 = Math.max(z2, at(8, cotN, tr, sunset, maghrib, lat, lon));
        double len = nightEnd - sunset;

        Times t = new Times();
        t.fajr = fajr;
        t.fajrEnd = Math.min(sunrise, fajr + fajrBeforeMin / 1440.0);
        t.sunrise = sunrise;
        t.zuhr = tr;
        t.z1 = z1; t.z2 = z2; t.a2 = a2;
        t.zuhrEnd = Math.max(z2, maghrib - asrMin / 1440.0);
        t.sunset = sunset; t.maghrib = maghrib; t.isha = isha;
        t.third1 = sunset + len / 3;
        t.midnight = mid;
        t.nextRise = nightEnd;
        t.nextFajr = nextDawn;
        return t;
    }

    /** ساعت:دقیقه به وقت ایران، گرد به پایین مثل نسخهٔ HTML. */
    public static String hhmm(double jd) {
        double frac = ((jd + 0.5 + TZ / 24.0) % 1.0 + 1.0) % 1.0;
        int mins = (int) Math.floor(frac * 1440.0);
        return String.format(java.util.Locale.US, "%02d:%02d", mins / 60, mins % 60);
    }
}
