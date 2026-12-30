p='widget/java/PrayerCalc.java'
s=open(p,encoding='utf-8').read()
def rep(a,b):
    global s
    assert a in s, a
    s=s.replace(a,b,1)
rep("public double sunset, maghrib, isha, third1, midnight;","public double sunset, maghrib, isha, third1, midnight, nextRise, nextFajr;")
rep("        double mid = sunset + (nextDawn - sunset) / 2;",
"        Cross cNR = firstRising(crossings(-0.833, sunset, sunset + 1, lat, lon));\n        double nightEnd = cNR != null ? cNR.jd : nextDawn;\n        double mid = sunset + (nightEnd - sunset) / 2;")
rep("double a2 = Math.max(z1, at(6,","double a2 = Math.max(z2, at(8,")
rep("double len = nextDawn - sunset;","double len = nightEnd - sunset;")
rep("t.fajrEnd = Math.min(sunrise, Math.max(fajr, sunrise - fajrBeforeMin / 1440.0));","t.fajrEnd = Math.min(sunrise, fajr + fajrBeforeMin / 1440.0);")
rep("        t.midnight = mid;","        t.midnight = mid;\n        t.nextRise = nightEnd;\n        t.nextFajr = nextDawn;")
open(p,'w',encoding='utf-8').write(s)
