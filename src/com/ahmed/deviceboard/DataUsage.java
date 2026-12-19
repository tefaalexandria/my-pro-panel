package com.ahmed.deviceboard;

import android.app.AppOpsManager;
import android.app.usage.NetworkStats;
import android.app.usage.NetworkStatsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.os.Process;

import com.ahmed.deviceboard.draw.Snap;
import com.ahmed.deviceboard.draw.Theme;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Per-app and device data usage from Android's own network stats. */
public class DataUsage {

    public static boolean hasAccess(Context c) {
        try {
            AppOpsManager ops = (AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
            int mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    public static long startOfToday() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    public static long startOfMonth() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private static Map<Integer, Long> byUid(Context c, long start, long end) {
        Map<Integer, Long> out = new HashMap<>();
        NetworkStatsManager nsm = (NetworkStatsManager) c.getSystemService(Context.NETWORK_STATS_SERVICE);
        if (nsm == null) return out;
        int[] types = {ConnectivityManager.TYPE_WIFI, ConnectivityManager.TYPE_MOBILE};
        for (int t : types) {
            NetworkStats stats = null;
            try {
                stats = nsm.querySummary(t, null, start, end);
                NetworkStats.Bucket b = new NetworkStats.Bucket();
                while (stats.hasNextBucket()) {
                    stats.getNextBucket(b);
                    Long cur = out.get(b.getUid());
                    long v = b.getRxBytes() + b.getTxBytes();
                    out.put(b.getUid(), (cur == null ? 0 : cur) + v);
                }
            } catch (Exception ignore) {
            } finally {
                if (stats != null) try { stats.close(); } catch (Exception ignore) { }
            }
        }
        return out;
    }

    public static long totalToday(Context c) {
        if (!hasAccess(c)) return -1;
        long total = 0;
        for (Long v : byUid(c, startOfToday(), System.currentTimeMillis()).values()) total += v;
        return total;
    }

    /** apps that were in front today, longest first, with the time they spent there */
    public static List<Snap.AppUse> topForeground(Context c, int max) {
        List<Snap.AppUse> out = new ArrayList<>();
        if (!hasAccess(c)) return out;
        PackageManager pm = c.getPackageManager();
        try {
            UsageStatsManager usm = (UsageStatsManager) c.getSystemService(Context.USAGE_STATS_SERVICE);
            List<UsageStats> list = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY,
                    startOfToday(), System.currentTimeMillis());
            if (list == null) return out;
            Map<String, UsageStats> best = new HashMap<>();
            for (UsageStats u : list) {
                UsageStats cur = best.get(u.getPackageName());
                if (cur == null || u.getTotalTimeInForeground() > cur.getTotalTimeInForeground()) {
                    best.put(u.getPackageName(), u);
                }
            }
            for (UsageStats u : best.values()) {
                long ms = u.getTotalTimeInForeground();
                if (ms < 60000L) continue;
                String label;
                try {
                    label = pm.getApplicationLabel(pm.getApplicationInfo(u.getPackageName(), 0)).toString();
                } catch (Exception e) {
                    label = u.getPackageName();
                }
                Snap.AppUse a = new Snap.AppUse(label, u.getPackageName(), 0, u.getLastTimeUsed());
                a.foregroundMs = ms;
                out.add(a);
            }
        } catch (Exception ignore) { }
        Collections.sort(out, new Comparator<Snap.AppUse>() {
            @Override public int compare(Snap.AppUse a, Snap.AppUse b) {
                return Long.compare(b.foregroundMs, a.foregroundMs);
            }
        });
        if (out.size() > max) out = new ArrayList<>(out.subList(0, max));
        return out;
    }

    static final int[] PALETTE = {Theme.RAM, Theme.CPU, Theme.BATT, Theme.ORANGE, Theme.STOR, Theme.STEPS, Theme.NET, 0xFFFF5C8A};

    static void decorate(PackageManager pm, List<Snap.AppUse> list) {
        for (int i = 0; i < list.size(); i++) {
            Snap.AppUse a = list.get(i);
            a.color = PALETTE[i % PALETTE.length];
            if (a.icon != null) continue;
            try {
                Drawable d = pm.getApplicationIcon(a.pkg);
                Bitmap bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
                Canvas cv = new Canvas(bmp);
                d.setBounds(0, 0, 96, 96);
                d.draw(cv);
                a.icon = bmp;
            } catch (Exception ignore) { }
        }
    }

    /** apps he actually used lately, newest first */
    public static List<Snap.AppUse> recent(Context c, int max) {
        List<Snap.AppUse> out = new ArrayList<>();
        if (!hasAccess(c)) return out;
        PackageManager pm = c.getPackageManager();
        try {
            UsageStatsManager usm = (UsageStatsManager) c.getSystemService(Context.USAGE_STATS_SERVICE);
            long from = System.currentTimeMillis() - 7L * 24 * 3600 * 1000;
            List<UsageStats> list = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, from, System.currentTimeMillis());
            if (list == null) return out;
            Map<String, UsageStats> best = new HashMap<>();
            for (UsageStats u : list) {
                UsageStats cur = best.get(u.getPackageName());
                if (cur == null || u.getLastTimeUsed() > cur.getLastTimeUsed()) best.put(u.getPackageName(), u);
            }
            for (UsageStats u : best.values()) {
                if (u.getLastTimeUsed() <= 0) continue;
                if (u.getPackageName().equals(c.getPackageName())) continue;
                String label;
                try {
                    label = pm.getApplicationLabel(pm.getApplicationInfo(u.getPackageName(), 0)).toString();
                } catch (Exception e) {
                    continue;
                }
                Snap.AppUse a = new Snap.AppUse(label, u.getPackageName(), 0, u.getLastTimeUsed());
                a.foregroundMs = u.getTotalTimeInForeground();
                out.add(a);
            }
        } catch (Exception ignore) { }
        Collections.sort(out, new Comparator<Snap.AppUse>() {
            @Override public int compare(Snap.AppUse a, Snap.AppUse b) {
                return Long.compare(b.lastUsed, a.lastUsed);
            }
        });
        if (out.size() > max) out = new ArrayList<>(out.subList(0, max));
        decorate(pm, out);
        return out;
    }

    private static Map<String, Long> lastUsed(Context c, long start, long end) {
        Map<String, Long> out = new HashMap<>();
        try {
            UsageStatsManager usm = (UsageStatsManager) c.getSystemService(Context.USAGE_STATS_SERVICE);
            List<UsageStats> list = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end);
            if (list != null) {
                for (UsageStats u : list) {
                    Long cur = out.get(u.getPackageName());
                    long v = u.getLastTimeUsed();
                    if (cur == null || v > cur) out.put(u.getPackageName(), v);
                }
            }
        } catch (Exception ignore) { }
        return out;
    }

    /** apps that moved data in the window, biggest first */
    public static List<Snap.AppUse> perApp(Context c, long start, long end, int max) {
        List<Snap.AppUse> out = new ArrayList<>();
        if (!hasAccess(c)) return out;
        Map<Integer, Long> uids = byUid(c, start, end);
        Map<String, Long> used = lastUsed(c, start, end);
        PackageManager pm = c.getPackageManager();
        Map<String, Long> byPackage = new HashMap<>();
        for (Map.Entry<Integer, Long> e : uids.entrySet()) {
            int uid = e.getKey();
            if (uid < 10000) continue;            // apps only, no kernel or system daemons
            String[] pkgs = pm.getPackagesForUid(uid);
            if (pkgs == null || pkgs.length == 0) continue;
            Long cur = byPackage.get(pkgs[0]);
            byPackage.put(pkgs[0], (cur == null ? 0 : cur) + e.getValue());
        }
        for (Map.Entry<String, Long> e : byPackage.entrySet()) {
            if (e.getValue() <= 0) continue;
            String label;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(e.getKey(), 0);
                label = pm.getApplicationLabel(ai).toString();
            } catch (Exception ex) {
                label = e.getKey();
            }
            Long lu = used.get(e.getKey());
            out.add(new Snap.AppUse(label, e.getKey(), e.getValue(), lu == null ? 0 : lu));
        }
        Collections.sort(out, new Comparator<Snap.AppUse>() {
            @Override public int compare(Snap.AppUse a, Snap.AppUse b) {
                return Long.compare(b.bytes, a.bytes);
            }
        });
        if (out.size() > max) out = new ArrayList<>(out.subList(0, max));
        decorate(pm, out);
        return out;
    }
}
