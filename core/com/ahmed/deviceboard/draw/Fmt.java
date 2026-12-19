package com.ahmed.deviceboard.draw;

import java.util.Locale;

public class Fmt {
    public static String bytes(long b) {
        if (b < 0) return "--";
        double kb = b / 1024.0;
        if (kb < 1000) return Math.round(kb) + " KB";
        double mb = kb / 1024.0;
        if (mb < 1000) return Math.round(mb) + " MB";
        return String.format(Locale.US, "%.1f GB", mb / 1024.0);
    }

    /** speed number without unit, one decimal under 10, integer above */
    public static String speedNum(double bps) {
        if (bps < 0) return "--";
        double mbps = bps * 8 / 1e6;
        if (mbps < 10) return String.format(Locale.US, "%.1f", mbps);
        return String.format(Locale.US, "%.0f", mbps);
    }

    public static String pct(float frac) {
        if (frac < 0) return "--";
        return Math.round(frac * 100) + "%";
    }

    public static String ago(long ms, long now) {
        if (ms <= 0) return "";
        long s = Math.max(0, (now - ms) / 1000);
        if (s < 90) return "دلوقتي";
        long m = s / 60;
        if (m < 60) return "من " + m + " د";
        long h = m / 60;
        if (h < 24) return "من " + h + " س";
        long dd = h / 24;
        return "من " + dd + " ي";
    }

    /** charging current, microamps in, "1.8 A" or "850 mA" out */
    public static String current(int ua) {
        int abs = Math.abs(ua);
        String sign = ua < 0 ? "-" : "";
        if (abs >= 1000000) return sign + String.format(Locale.US, "%.1f A", abs / 1e6);
        return sign + Math.round(abs / 1000f) + " mA";
    }

    /** watts from two measured readings: microamps and millivolts */
    public static String watts(int ua, int mv) {
        return watts(new int[]{ua, mv});
    }

    public static String watts(int[] uaMv) {
        if (uaMv == null || uaMv.length < 2) return "";
        int ua = uaMv[0], mv = uaMv[1];
        if (mv <= 0 || ua == 0) return "";
        double w = Math.abs(ua) / 1e6 * mv / 1000.0;
        if (w <= 0) return "";
        return String.format(Locale.US, "%.1f W", w);
    }

    /** 2 h 14 m as "2 س 14 د" */
    public static String dur(long ms) {
        if (ms <= 0) return "";
        long min = ms / 60000L;
        long h = min / 60, m = min % 60;
        if (h <= 0) return m + " د";
        return h + " س " + m + " د";
    }

    public static String volts(int mv) {
        if (mv <= 0) return "";
        return String.format(Locale.US, "%.2f V", mv / 1000.0);
    }

    public static String deg(int tenthsC) {
        if (tenthsC <= -90) return "";
        return String.format(Locale.US, "%.1f°", tenthsC / 10.0);
    }

    public static float clamp(float v, float lo, float hi) { return v < lo ? lo : (v > hi ? hi : v); }
}
