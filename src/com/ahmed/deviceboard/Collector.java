package com.ahmed.deviceboard;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.TrafficStats;
import android.os.BatteryManager;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemClock;

import com.ahmed.deviceboard.draw.Snap;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Calendar;
import java.util.Locale;

/** Reads what the phone will actually report. Unknown values stay at Snap.UNKNOWN. */
public class Collector {
    private final Context ctx;
    private final Prefs prefs;

    public Collector(Context c) {
        ctx = c.getApplicationContext();
        prefs = new Prefs(ctx);
    }

    private long[] stat() {
        BufferedReader r = null;
        try {
            r = new BufferedReader(new FileReader("/proc/stat"));
            String line = r.readLine();
            if (line == null || !line.startsWith("cpu")) return null;
            String[] p = line.trim().split("\\s+");
            long total = 0;
            for (int i = 1; i < p.length; i++) total += Long.parseLong(p[i]);
            long idle = Long.parseLong(p[4]);
            if (p.length > 5) idle += Long.parseLong(p[5]);
            return new long[]{total, idle};
        } catch (Exception e) {
            return null;
        } finally {
            if (r != null) try { r.close(); } catch (Exception ignore) { }
        }
    }

    private int readIntFile(String path) {
        BufferedReader r = null;
        try {
            r = new BufferedReader(new FileReader(path));
            String line = r.readLine();
            if (line == null) return -1;
            return Integer.parseInt(line.trim());
        } catch (Exception e) {
            return -1;
        } finally {
            if (r != null) try { r.close(); } catch (Exception ignore) { }
        }
    }

    /** HyperOS hides /proc/stat; the per-core clock is still readable, so report that instead */
    private void readCpuClock(Snap s) {
        int cores = Runtime.getRuntime().availableProcessors();
        s.cpuCores = cores;
        long sum = 0;
        int n = 0, max = 0;
        for (int i = 0; i < cores; i++) {
            String base = "/sys/devices/system/cpu/cpu" + i + "/cpufreq/";
            int cur = readIntFile(base + "scaling_cur_freq");
            int mx = readIntFile(base + "cpuinfo_max_freq");
            if (cur > 0) { sum += cur; n++; }
            if (mx > max) max = mx;
        }
        if (n > 0) s.cpuFreqMhz = Math.round(sum / (float) n / 1000f);
        if (max > 0) s.cpuMaxMhz = Math.round(max / 1000f);
    }

    private void readRam(Snap s) {
        try {
            ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            s.ramTotal = mi.totalMem;
            s.ramUsed = mi.totalMem - mi.availMem;
            s.ramAvail = mi.availMem;
        } catch (Exception ignore) { }
    }

    private void readStorage(Snap s) {
        try {
            StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
            s.storTotal = fs.getTotalBytes();
            s.storUsed = fs.getTotalBytes() - fs.getAvailableBytes();
        } catch (Exception ignore) { }
    }

    private void readBattery(Snap s) {
        try {
            Intent i = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i == null) return;
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (level >= 0 && scale > 0) s.batt = Math.round(level * 100f / scale);
            int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            s.charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
            int mv = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
            s.battMv = mv;
            s.battCellMv = batteryMv();
            s.battTempTenths = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -100);
            currentText(s, s.charging, mv);
            if (!s.charging && prefs.unplugTs() == 0) prefs.setUnplugTs(System.currentTimeMillis());
            if (s.charging && prefs.unplugTs() != 0) prefs.setUnplugTs(0);
        } catch (Exception ignore) { }
    }

    /**
     * One side of the circuit only: amps, volts and watts all come from the charger or all from the
     * cell, so the three numbers on the screen always multiply out. Never mix, never assume a voltage.
     */
    private void currentText(Snap s, boolean charging, int intentMv) {
        s.battCurrent = "";
        s.battAmps = "";
        s.battWatts = "";
        s.battSide = "";
        s.battVoltsMv = -1;

        int ua = Integer.MIN_VALUE;
        try {
            BatteryManager bm = (BatteryManager) ctx.getSystemService(Context.BATTERY_SERVICE);
            if (bm != null) ua = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        } catch (Exception ignore) { }
        boolean haveCellAmps = ua != Integer.MIN_VALUE && ua != 0 && Math.abs(ua) >= 1000;

        if (!charging) {
            if (!haveCellAmps) return;
            if (ua > 0) ua = -ua;                  // not charging: a positive reading is the draw
            s.battSide = "battery";
            s.battAmps = com.ahmed.deviceboard.draw.Fmt.current(ua);
            s.battVoltsMv = cellMv(intentMv);
            s.battCurrent = s.battAmps;
            return;
        }

        int[] charger = chargerSide();
        if (charger != null) {
            s.battSide = "charger";
            s.battAmps = com.ahmed.deviceboard.draw.Fmt.current(charger[0]);
            s.battVoltsMv = charger[1];
            s.battWatts = com.ahmed.deviceboard.draw.Fmt.watts(charger);
        } else if (haveCellAmps) {
            if (ua < 0) ua = -ua;                  // some ROMs report the opposite sign
            s.battSide = "battery";
            s.battAmps = com.ahmed.deviceboard.draw.Fmt.current(ua);
            int v = cellMv(intentMv);
            s.battVoltsMv = v;
            if (v > 0) s.battWatts = com.ahmed.deviceboard.draw.Fmt.watts(new int[]{ua, v});
        }
        s.battCurrent = s.battAmps.isEmpty() ? s.battWatts
                : (s.battWatts.isEmpty() ? s.battAmps : s.battAmps + " · " + s.battWatts);
    }

    /** the cell's own voltage: sysfs first, the battery intent only as a fallback */
    private int cellMv(int intentMv) {
        int v = batteryMv();
        return v > 0 ? v : (intentMv > 0 ? intentMv : -1);
    }

    /** the battery's own voltage in mV from sysfs, 0 when the phone does not expose it */
    private int batteryMv() {
        try {
            String v = readFile("/sys/class/power_supply/battery/voltage_now");
            if (v.isEmpty()) return 0;
            long uv = Long.parseLong(v.trim());
            return (int) Math.round(uv / 1000.0);      // microvolts
        } catch (Throwable t) {
            return 0;
        }
    }

    /** voltage and current the charger is pushing in, from sysfs, null when the phone exposes neither */
    private int[] chargerSide() {
        String[] dirs = {"usb", "charger", "main", "pcim", "dc", "wireless"};
        for (String dir : dirs) {
            try {
                String base = "/sys/class/power_supply/" + dir + "/";
                String vs = readFile(base + "voltage_now");
                String cs = readFile(base + "current_now");
                if (vs.isEmpty() || cs.isEmpty()) continue;
                long uv = Long.parseLong(vs.trim());
                long ua = Math.abs(Long.parseLong(cs.trim()));
                if (uv <= 0 || ua <= 0) continue;
                return new int[]{(int) Math.min(Integer.MAX_VALUE, ua), (int) Math.round(uv / 1000.0)};
            } catch (Throwable ignore) { }
        }
        return null;
    }

    private String readFile(String path) {
        java.io.InputStream in = null;
        try {
            in = new java.io.FileInputStream(path);
            byte[] buf = new byte[64];
            int n = in.read(buf);
            return n <= 0 ? "" : new String(buf, 0, n, "UTF-8").trim();
        } catch (Throwable t) {
            return "";
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignore) { }
        }
    }

    /** the HyperOS cleaner screen, if this phone has one we can actually open */
    private String cleaner() {
        if (prefs.cleanerChecked()) return prefs.cleaner();
        String[][] cand = {
                {"com.miui.securitycenter", "com.miui.cleanmaster.activity.MainActivity"},
                {"com.miui.securitycenter", "com.miui.securitycenter.activity.MainActivity"},
                {"com.miui.securitycenter", "com.miui.ram.MainActivity"}
        };
        String found = "";
        for (String[] c : cand) {
            try {
                android.content.ComponentName cn = new android.content.ComponentName(c[0], c[1]);
                Intent i = new Intent().setComponent(cn);
                if (ctx.getPackageManager().resolveActivity(i, 0) != null) { found = c[0] + "/" + c[1]; break; }
            } catch (Exception ignore) { }
        }
        prefs.setCleaner(found);
        prefs.setCleanerChecked();
        return found;
    }

    private static final float[] NET = new float[60];
    private static int netPos, netFill;

    private static void pushNet(double bps) {
        synchronized (NET) {
            double mbps = bps * 8 / 1e6;
            float f = (float) (Math.log10(1 + Math.max(0, mbps)) / Math.log10(101));
            NET[netPos] = Math.max(0, Math.min(1, f));
            netPos = (netPos + 1) % NET.length;
            if (netFill < NET.length) netFill++;
        }
    }

    public static float[] netHistory() {
        synchronized (NET) {
            float[] out = new float[netFill];
            for (int i = 0; i < netFill; i++) out[i] = NET[(netPos - netFill + i + NET.length) % NET.length];
            return out;
        }
    }

    /** the live rate from the one sampler, plus one point on the sparkline when it is real */
    public void speed(Snap s) {
        NetRate.Sample n = NetRate.sample();
        s.downBps = n.valid ? n.downBps : -1;
        s.upBps = n.valid ? n.upBps : -1;
        s.netSrc = NetRate.source();
        if (n.valid) pushNet(n.downBps);
    }

    private void stamp(Snap s) {
        s.stampMs = System.currentTimeMillis();
        Calendar cal = Calendar.getInstance();
        s.time = String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE));
        String[] wd = {"الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};
        String[] mo = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
        s.date = wd[cal.get(Calendar.DAY_OF_WEEK) - 1] + " " + cal.get(Calendar.DAY_OF_MONTH) + " " + mo[cal.get(Calendar.MONTH)];
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        s.night = hour < 6 || hour >= 18;
    }

    /** one reading; sampleMs is the window used for cpu and network speed */
    public Snap collect(long sampleMs) {
        Snap s = new Snap();
        long[] a = stat();
        long t0 = SystemClock.elapsedRealtime();
        if (sampleMs > 0) {
            try { Thread.sleep(sampleMs); } catch (InterruptedException ignore) { }
        }
        long[] b = stat();

        if (a != null && b != null) {
            long dt = b[0] - a[0], di = b[1] - a[1];
            if (dt > 0) s.cpu = Math.max(0, Math.min(100, 100f * (dt - di) / dt));
        }
        if (s.cpu < 0) readCpuClock(s);
        // the rate is never measured here: it comes from the one sampler, so every surface agrees
        NetRate.Sample nr = NetRate.latest();
        s.downBps = nr.valid ? nr.downBps : -1;
        s.upBps = nr.valid ? nr.upBps : -1;
        s.netSrc = NetRate.source();

        readRam(s);
        readStorage(s);
        readBattery(s);
        stamp(s);
        s.todayBytes = DataUsage.totalToday(ctx);
        s.steps = Steps.today(ctx, prefs);
        s.locOk = Where.allowed(ctx);
        if (s.locOk && Where.fixStale(prefs)) Where.fix(ctx, prefs);
        s.place = Where.place(prefs);
        float wt = prefs.weatherTemp();
        s.tempC = wt <= -90 ? Float.NaN : wt;
        s.cond = Weather.condition(prefs.weatherCode());
        s.spark = prefs.spark();
        if (s.cpu >= 0) prefs.addSpark(s.cpu);
        s.usageAccess = DataUsage.hasAccess(ctx);
        s.activityOk = Steps.hasPermission(ctx);
        s.notifOk = Alerts.canNotify(ctx);
        try {
            s.installOk = android.os.Build.VERSION.SDK_INT < 26 || ctx.getPackageManager().canRequestPackageInstalls();
        } catch (Exception ignore) { }
        try {
            android.os.PowerManager pm = (android.os.PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            s.battOk = pm != null && pm.isIgnoringBatteryOptimizations(ctx.getPackageName());
        } catch (Exception ignore) { }
        s.alertData = prefs.alertData();
        s.alertBatt = prefs.alertBatt();
        s.alertStorage = prefs.alertStor();
        s.netSpark = netHistory();
        s.liveWidget = prefs.liveWidget();
        s.memCleaner = cleaner();
        if (s.batt >= 0) prefs.addBattSample(s.batt, System.currentTimeMillis());
        return s;
    }
}
