package com.ahmed.deviceboard;

import android.app.usage.StorageStats;
import android.app.usage.StorageStatsManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.os.storage.StorageManager;
import android.provider.MediaStore;

import com.ahmed.deviceboard.draw.Detail;
import com.ahmed.deviceboard.draw.Fmt;
import com.ahmed.deviceboard.draw.Snap;
import com.ahmed.deviceboard.draw.Theme;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Builds the six detail screens from what the phone reports. Nothing here is invented. */
public class Details {

    public static final String[] KINDS = {"batt", "stor", "cpu", "ram", "steps", "weather"};

    public static String title(String kind) {
        if ("batt".equals(kind)) return "البطارية";
        if ("stor".equals(kind)) return "التخزين";
        if ("cpu".equals(kind)) return "المعالج";
        if ("ram".equals(kind)) return "الرام";
        if ("steps".equals(kind)) return "الخطوات";
        if ("weather".equals(kind)) return "الطقس";
        return "";
    }

    public static Detail build(Context c, String kind) { return build(c, kind, -1); }

    /** freedBytes < 0 means the clean button has not been pressed yet */
    public static Detail build(Context c, String kind, long freedBytes) {
        Prefs p = new Prefs(c);
        if ("batt".equals(kind)) return battery(c, p);
        if ("stor".equals(kind)) return storage(c);
        if ("cpu".equals(kind)) return cpu(c, p);
        if ("ram".equals(kind)) return ram(c, freedBytes);
        if ("steps".equals(kind)) return steps(c, p);
        if ("weather".equals(kind)) return weather(c, p);
        Detail d = new Detail();
        d.title = title(kind);
        return d;
    }

    private static Detail battery(Context c, Prefs p) {
        return batteryFrom(new Collector(c).collect(60), p);
    }

    /** the battery screen's own layout, from a reading, so it can be checked without the phone */
    public static Detail batteryFrom(Snap s, Prefs p) {
        Detail d = new Detail();
        d.title = "البطارية";
        d.big = s.batt >= 0 ? String.valueOf(s.batt) : "--";
        d.bigUnit = s.batt >= 0 ? "%" : "";
        d.frac = s.batt >= 0 ? s.batt / 100f : -1f;
        d.accent = s.batt >= 0 && s.batt <= 20 ? Theme.RED : (s.batt >= 0 && s.batt <= 40 ? Theme.ORANGE : Theme.GREEN);
        d.sub = s.charging ? "بيتشحن" : "مش بيتشحن";   // the current and watts have their own rows

        // every number on this screen comes from one side of the circuit, so they always add up
        boolean fromCharger = "charger".equals(s.battSide);
        d.rows.add(new Detail.Row(fromCharger ? "تيار الشاحن" : "التيار",
                s.battAmps.isEmpty() ? "--" : s.battAmps));
        d.rows.add(new Detail.Row(fromCharger ? "جهد الشاحن" : "الجهد",
                s.battVoltsMv > 0 ? Fmt.volts(s.battVoltsMv) : "--"));
        if (!s.battWatts.isEmpty()) {
            d.rows.add(new Detail.Row(fromCharger ? "واط الشاحن" : "الواط", s.battWatts));
        }
        d.rows.add(new Detail.Row("الحرارة", s.battTempTenths > -90 ? Fmt.deg(s.battTempTenths) : "--"));
        long unplug = p.unplugTs();
        if (!s.charging && unplug > 0) {
            d.rows.add(new Detail.Row("من آخر فصل", Fmt.dur(System.currentTimeMillis() - unplug)));
        }
        float[] hist = p.battHistory();
        if (hist.length > 3) {
            d.chart = hist;
            d.chartNote = "آخر " + Math.max(1, hist.length / 6) + " ساعات";
        }
        return d;
    }

    private static long mediaSize(Context c, android.net.Uri uri) {
        long total = 0;
        android.database.Cursor cur = null;
        try {
            cur = c.getContentResolver().query(uri, new String[]{MediaStore.MediaColumns.SIZE}, null, null, null);
            if (cur != null) {
                while (cur.moveToNext()) total += cur.getLong(0);
            }
        } catch (Exception ignore) {
        } finally {
            if (cur != null) try { cur.close(); } catch (Exception ignore) { }
        }
        return total;
    }

    private static Detail storage(Context c) {
        Detail d = new Detail();
        d.title = "التخزين";
        long total = -1, used = -1;
        try {
            StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
            total = fs.getTotalBytes();
            used = total - fs.getAvailableBytes();
        } catch (Exception ignore) { }

        long apps = 0, cache = 0;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                StorageStatsManager ssm = (StorageStatsManager) c.getSystemService(Context.STORAGE_STATS_SERVICE);
                Set<Integer> uids = new HashSet<>();
                for (ApplicationInfo ai : c.getPackageManager().getInstalledApplications(0)) uids.add(ai.uid);
                for (int uid : uids) {
                    try {
                        StorageStats st = ssm.queryStatsForUid(StorageManager.UUID_DEFAULT, uid);
                        apps += st.getAppBytes() + st.getDataBytes();
                        cache += st.getCacheBytes();
                    } catch (Exception ignore) { }
                }
            } catch (Exception ignore) { }
        }
        long images = mediaSize(c, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        long video = mediaSize(c, MediaStore.Video.Media.EXTERNAL_CONTENT_URI);
        long audio = mediaSize(c, MediaStore.Audio.Media.EXTERNAL_CONTENT_URI);
        long known = apps + cache + images + video + audio;
        long other = used > known ? used - known : 0;

        d.big = used > 0 && total > 0 ? String.valueOf(Math.round(used * 100f / total)) : "--";
        d.bigUnit = used > 0 && total > 0 ? "%" : "";
        d.frac = used > 0 && total > 0 ? (float) used / total : -1f;
        d.accent = d.frac > 0.9f ? Theme.RED : (d.frac > 0.75f ? Theme.ORANGE : Theme.BLUE);
        d.sub = used > 0 ? Fmt.bytes(used) + " من " + Fmt.bytes(total) : "";

        if (used <= 0) {
            d.rows.add(new Detail.Row("القراية", "--"));
            return d;
        }
        long base = Math.max(1, used);
        d.barsTitle = "التفصيل";
        d.bars.add(new Detail.Bar("تطبيقات", Fmt.bytes(apps), apps / (float) base));
        d.bars.add(new Detail.Bar("كاش", Fmt.bytes(cache), cache / (float) base));
        d.bars.add(new Detail.Bar("صور", Fmt.bytes(images), images / (float) base));
        d.bars.add(new Detail.Bar("فيديو", Fmt.bytes(video), video / (float) base));
        d.bars.add(new Detail.Bar("صوت", Fmt.bytes(audio), audio / (float) base));
        d.bars.add(new Detail.Bar("ملفات تانية", Fmt.bytes(other), other / (float) base));
        return d;
    }

    /** Cached memory from /proc/meminfo, -1 when the kernel hides it */
    static long cachedMemory() {
        java.io.BufferedReader r = null;
        try {
            r = new java.io.BufferedReader(new java.io.FileReader("/proc/meminfo"));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("Cached:")) {
                    String[] p = line.trim().split("\\s+");
                    if (p.length >= 2) return Long.parseLong(p[1]) * 1024L;
                }
            }
        } catch (Exception ignore) {
        } finally {
            if (r != null) try { r.close(); } catch (Exception ignore) { }
        }
        return -1;
    }

    private static List<Detail.Bar> usageBars(Context c, int max) {
        List<Snap.AppUse> apps = DataUsage.topForeground(c, max);
        List<Detail.Bar> bars = new ArrayList<>();
        long top = 1;
        for (Snap.AppUse a : apps) top = Math.max(top, a.foregroundMs);
        for (Snap.AppUse a : apps) {
            bars.add(new Detail.Bar(a.name, Fmt.dur(a.foregroundMs), a.foregroundMs / (float) top));
        }
        return bars;
    }

    private static Detail cpu(Context c, Prefs p) {
        Snap s = new Collector(c).collect(120);
        Detail d = new Detail();
        d.title = "المعالج";
        boolean hasLoad = s.cpu >= 0;
        boolean hasFreq = !hasLoad && s.cpuFreqMhz > 0;
        d.big = hasLoad ? String.valueOf(Math.round(s.cpu))
                : (hasFreq ? String.format(java.util.Locale.US, "%.1f", s.cpuFreqMhz / 1000.0) : "--");
        d.bigUnit = hasLoad ? "%" : (hasFreq ? "GHz" : "");
        d.frac = hasLoad ? s.cpu / 100f
                : (hasFreq && s.cpuMaxMhz > 0 ? (float) s.cpuFreqMhz / s.cpuMaxMhz : -1f);
        d.accent = Theme.GREEN;
        d.sub = hasLoad ? "دلوقتي" : (hasFreq ? s.cpuCores + " أنوية" : "");
        if (hasFreq) {
            d.rows.add(new Detail.Row("الأنوية", String.valueOf(s.cpuCores)));
            if (s.cpuMaxMhz > 0) d.rows.add(new Detail.Row("أقصى تردد", String.format(java.util.Locale.US, "%.1f GHz", s.cpuMaxMhz / 1000.0)));
        }
        float[] spark = p.spark();
        if (spark.length > 3) {
            d.chart = spark;
            d.chartNote = "آخر " + spark.length + " قراية";
        }
        d.barsTitle = "أكثر التطبيقات استخدامًا";
        d.bars.addAll(usageBars(c, 8));
        return d;
    }

    private static Detail ram(Context c, long freedBytes) {
        Snap s = new Collector(c).collect(60);
        Detail d = new Detail();
        d.title = "الرام";
        boolean ok = s.ramTotal > 0 && s.ramUsed >= 0;
        d.big = ok ? String.format(java.util.Locale.US, "%.1f", s.ramUsed / 1073741824.0) : "--";
        d.bigUnit = ok ? "GB" : "";
        d.frac = ok ? (float) s.ramUsed / s.ramTotal : -1f;
        d.accent = d.frac > 0.85f ? Theme.ORANGE : Theme.BLUE;
        d.sub = ok ? "من " + String.format(java.util.Locale.US, "%.0f", s.ramTotal / 1073741824.0) + " GB" : "";
        if (ok) {
            d.rows.add(new Detail.Row("المستخدمة", Fmt.bytes(s.ramUsed)));
            d.rows.add(new Detail.Row("المتاحة", Fmt.bytes(s.ramAvail)));
            long cached = cachedMemory();
            if (cached > 0) d.rows.add(new Detail.Row("الكاش", Fmt.bytes(cached)));
            d.rows.add(new Detail.Row("الكل", Fmt.bytes(s.ramTotal)));
        }
        d.actionLabel = "تنظيف";
        d.note = "أندرويد مش بيسمح لأي تطبيق يمسح كاش تطبيق تاني.";
        if (freedBytes >= 0) {
            d.rows.add(new Detail.Row("اتفضل مساحة",
                    freedBytes > 0 ? Fmt.bytes(freedBytes) : "مفيش حاجة تتمسح"));
        }
        d.barsTitle = "استخدمته قريب";
        for (Snap.AppUse a : DataUsage.recent(c, 8)) {
            Detail.AppRow row = new Detail.AppRow(a.name, a.pkg, Fmt.ago(a.lastUsed, System.currentTimeMillis()));
            row.icon = a.icon;
            row.color = a.color;
            d.appRows.add(row);
        }
        return d;
    }

    private static Detail steps(Context c, Prefs p) {
        Snap s = new Collector(c).collect(60);
        Detail d = new Detail();
        d.title = "الخطوات";
        d.big = s.steps >= 0 ? String.valueOf(s.steps) : "--";
        d.bigUnit = s.steps >= 0 ? "خطوة" : "";
        d.frac = s.steps >= 0 ? Math.min(1f, s.steps / (float) s.stepGoal) : -1f;
        d.accent = Theme.CYAN;
        d.sub = s.steps >= 0 ? "من " + s.stepGoal : "";

        float[] week = new float[7];
        int have = 0;
        Calendar cal = Calendar.getInstance();
        for (int i = 6; i >= 0; i--) {
            Calendar day = (Calendar) cal.clone();
            day.add(Calendar.DAY_OF_YEAR, -i);
            int key = day.get(Calendar.DAY_OF_YEAR) + day.get(Calendar.YEAR) * 1000;
            int v = p.stepsOn(key);
            if (i == 0 && s.steps >= 0) v = s.steps;
            week[6 - i] = v < 0 ? 0 : v;
            if (v >= 0) have++;
        }
        if (have > 0) {
            d.chart = week;
            d.chartNote = "آخر 7 أيام";
        }
        if (s.steps >= 0) {
            d.rows.add(new Detail.Row("النهاردة", String.valueOf(s.steps)));
            d.rows.add(new Detail.Row("الفاضل للهدف", String.valueOf(Math.max(0, s.stepGoal - s.steps))));
        }
        return d;
    }

    private static Detail weather(Context c, Prefs p) {
        if (Weather.forecastStale(p)) Weather.refreshForecast(c);
        Detail d = new Detail();
        d.title = "الطقس";
        Snap s = new Collector(c).collect(60);
        boolean hasTemp = !Float.isNaN(s.tempC);
        d.big = hasTemp ? String.valueOf(Math.round(s.tempC)) : "--";
        d.bigUnit = hasTemp ? "°" : "";
        d.frac = -1f;
        d.accent = Theme.ORANGE;
        d.sub = s.cond.isEmpty() ? s.place : s.cond + " · " + s.place;

        String csv = p.forecast();
        if (csv.isEmpty()) {
            d.rows.add(new Detail.Row("الخمس أيام", "مفيش اتصال"));
            return d;
        }
        String[] wd = {"الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};
        for (String part : csv.split(";")) {
            String[] f = part.split("\\|");
            if (f.length < 4) continue;
            String label = f[0];
            try {
                String[] ymd = f[0].split("-");
                Calendar cal = Calendar.getInstance();
                cal.set(Integer.parseInt(ymd[0]), Integer.parseInt(ymd[1]) - 1, Integer.parseInt(ymd[2]));
                label = wd[cal.get(Calendar.DAY_OF_WEEK) - 1];
            } catch (Exception ignore) { }
            String cond = Weather.condition(Integer.parseInt(f[3]));
            String val = f[2] + "° / " + f[1] + "°" + (cond.isEmpty() ? "" : " · " + cond);
            d.rows.add(new Detail.Row(label, val));
        }
        return d;
    }
}
