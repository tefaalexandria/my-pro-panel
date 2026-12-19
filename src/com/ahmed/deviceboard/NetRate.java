package com.ahmed.deviceboard;

import android.net.TrafficStats;
import android.os.SystemClock;

/**
 * The one place the live speed is measured: two readings of a byte counter taken a known interval
 * apart, published once, and read by the card, the notification, the widget and the floating pill
 * from that one value. No interval yet means no number - never a zero standing in for "I do not know".
 *
 * Three counters are read every tick: TrafficStats, /proc/net/dev and /sys/class/net. Some ROMs leave
 * TrafficStats frozen for third-party apps, so the source that actually moves wins; the kernel counters
 * are preferred when nothing is moving, because on those ROMs they are the only ones that ever move.
 */
public class NetRate {

    public static class Sample {
        public final double downBps, upBps;      // -1 when nothing was measured
        public final boolean valid;
        Sample(double d, double u, boolean v) { downBps = d; upBps = u; valid = v; }
    }

    private static final long MIN_INTERVAL = 700;   // ms between the two reads that make a rate
    private static final long STALE = 3500;         // nothing measured for this long = unknown

    public static final int TRAFFICSTATS = 0, PROC = 1, SYSFS = 2;
    private static final int TS = TRAFFICSTATS, N = 3;
    private static final boolean[] enabled = {true, true, true};
    private static final String[] NAME = {"trafficstats", "proc", "sysfs"};

    private static final long[] lastRx = new long[N], lastTx = new long[N], lastT = new long[N];
    private static final double[] down = new double[N], up = new double[N];
    private static final long[] at = new long[N];
    private static int chosen = -1;
    private static long lastAny = -1;

    static {
        reset();
    }

    /** take a reading; safe to call from more than one ticker, only one interval is consumed */
    public static synchronized Sample sample() {
        long now = SystemClock.elapsedRealtime();
        if (lastAny >= 0 && now - lastAny < MIN_INTERVAL) return latest();
        lastAny = now;

        boolean anyRead = false;
        for (int i = 0; i < N; i++) {
            long[] c = counters(i);
            if (c == null) continue;
            anyRead = true;
            long rx = c[0], tx = c[1];
            if (lastT[i] >= 0 && rx >= lastRx[i] && tx >= lastTx[i]) {
                long dt = now - lastT[i];
                if (dt >= MIN_INTERVAL) {
                    down[i] = (rx - lastRx[i]) * 1000.0 / dt;
                    up[i] = (tx - lastTx[i]) * 1000.0 / dt;
                    at[i] = now;
                }
            }
            lastRx[i] = rx;
            lastTx[i] = tx;
            lastT[i] = now;
        }
        if (!anyRead) return latest();

        // whichever counter actually moved wins; when nothing moved, the kernel counters are the ones
        // trusted first, because a frozen TrafficStats still reports a very convincing zero
        int best = -1;
        double bestSum = 0;
        for (int i = 0; i < N; i++) {
            if (at[i] != now) continue;
            double sum = down[i] + up[i];
            if (sum > bestSum) { bestSum = sum; best = i; }
        }
        if (best < 0) {
            for (int i : new int[]{PROC, SYSFS, TS}) {
                if (at[i] == now) { best = i; break; }
            }
        }
        if (best >= 0) chosen = best;
        return latest();
    }

    /** the last measured rate; invalid until two reads exist, and again once it goes stale */
    public static synchronized Sample latest() {
        if (chosen < 0 || at[chosen] < 0 || SystemClock.elapsedRealtime() - at[chosen] > STALE) {
            return new Sample(-1, -1, false);
        }
        return new Sample(down[chosen], up[chosen], true);
    }

    public static synchronized void reset() {
        for (int i = 0; i < N; i++) {
            lastRx[i] = lastTx[i] = lastT[i] = -1;
            down[i] = up[i] = -1;
            at[i] = -1;
        }
        chosen = -1;
        lastAny = -1;
    }

    /** tests only: pin the counters so the rate math can be checked without a phone */
    public static synchronized void setEnabled(int which, boolean on) {
        enabled[which] = on;
        reset();
    }

    /** which counter the rate is coming from: "trafficstats", "proc" or "sysfs" */
    public static synchronized String source() {
        return chosen < 0 ? "" : NAME[chosen];
    }

    /** every counter as it reads right now, for the diagnostic line: {rx, tx} per source, null when unreadable */
    public static long[][] raw() {
        long[][] out = new long[N][];
        for (int i = 0; i < N; i++) out[i] = counters(i);
        return out;
    }

    private static long[] counters(int which) {
        if (!enabled[which]) return null;
        if (which == TS) {
            try {
                long rx = TrafficStats.getTotalRxBytes(), tx = TrafficStats.getTotalTxBytes();
                if (rx >= 0 && tx >= 0) return new long[]{rx, tx};
            } catch (Throwable ignore) { }
            return null;
        }
        if (which == PROC) return procNetDev();
        return sysfs();
    }

    /** the kernel's own interface counters, one line per interface in /proc/net/dev */
    private static long[] procNetDev() {
        java.io.InputStream in = null;
        try {
            in = new java.io.FileInputStream("/proc/net/dev");
            byte[] buf = new byte[8192];
            StringBuilder sb = new StringBuilder();
            int n;
            while ((n = in.read(buf)) > 0) sb.append(new String(buf, 0, n, "UTF-8"));
            return parseProcNetDev(sb.toString());
        } catch (Throwable t) {
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignore) { }
        }
    }

    /** sums rx and tx bytes over the real interfaces; null when nothing could be read */
    public static long[] parseProcNetDev(String text) {
        if (text == null || text.isEmpty()) return null;
        long rx = 0, tx = 0;
        boolean any = false;
        String[] lines = text.split("\n");
        for (String line : lines) {
            int c = line.indexOf(':');
            if (c <= 0) continue;                       // the two header lines have no colon
            String name = line.substring(0, c).trim();
            if (name.isEmpty() || "lo".equals(name)) continue;
            String[] f = line.substring(c + 1).trim().split("\\s+");
            if (f.length < 9) continue;
            try {
                rx += Long.parseLong(f[0]);
                tx += Long.parseLong(f[8]);
                any = true;
            } catch (NumberFormatException ignore) { }
        }
        return any ? new long[]{rx, tx} : null;
    }

    /** the interface byte counters under /sys/class/net, when that tree is readable */
    private static long[] sysfs() {
        try {
            java.io.File dir = new java.io.File("/sys/class/net");
            String[] ifaces = dir.list();
            if (ifaces == null) return null;
            long rx = 0, tx = 0;
            boolean any = false;
            for (String i : ifaces) {
                if ("lo".equals(i)) continue;
                long r = read("/sys/class/net/" + i + "/statistics/rx_bytes");
                long t = read("/sys/class/net/" + i + "/statistics/tx_bytes");
                if (r < 0 || t < 0) continue;
                rx += r;
                tx += t;
                any = true;
            }
            return any ? new long[]{rx, tx} : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static long read(String path) {
        java.io.InputStream in = null;
        try {
            in = new java.io.FileInputStream(path);
            byte[] b = new byte[32];
            int n = in.read(b);
            if (n <= 0) return -1;
            return Long.parseLong(new String(b, 0, n, "UTF-8").trim());
        } catch (Throwable t) {
            return -1;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignore) { }
        }
    }
}
