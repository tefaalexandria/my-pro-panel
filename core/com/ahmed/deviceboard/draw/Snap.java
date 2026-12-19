package com.ahmed.deviceboard.draw;

import java.util.ArrayList;
import java.util.List;

/** One reading of the device. Values that could not be read stay at their "unknown" sentinel. */
public class Snap {
    public static final float UNKNOWN = -1f;

    public float cpu = UNKNOWN;          // percent 0..100
    public int cpuCores = -1;            // when load is not readable, the clock is
    public int cpuFreqMhz = -1, cpuMaxMhz = -1;
    public long ramUsed = -1, ramTotal = -1, ramAvail = -1;
    public long storUsed = -1, storTotal = -1;
    public int batt = -1;                // percent
    public boolean charging;
    public String battCurrent = "";        // the draw line under the ring, empty when the phone does not report it
    public String battAmps = "", battWatts = "";   // split out for the charging indicator
    public String battSide = "";          // which side amps, volts and watts all came from
    public int battVoltsMv = -1;          // the voltage belonging to that same side
    public int battMv = -1, battTempTenths = -100;
    public int battCellMv = -1;          // the battery cell's own voltage, when sysfs exposes it      // "1.8 A - 9.2 W", empty when the phone does not report it
    public double downBps = -1, upBps = -1;   // -1 = no interval measured yet, never 0 as a stand-in
    public String netSrc = "";
    public long todayBytes = -1;         // device total today (rx+tx)
    public int steps = -1;
    public int stepGoal = 8000;

    public float tempC = Float.NaN;   // NaN when unknown
    public String cond = "";
    public String place = "سيدي جابر";
    public boolean night;

    public long stampMs = 0;          // when this reading was taken
    public boolean stale;             // older than the freshness window: say so, never pretend
    public String stampTime = "";     // that moment as "6:00 م"
    public String time = "--:--";
    public String date = "";

    public float[] spark = new float[0];  // cpu history, oldest first, 0..100
    public float[] netSpark = new float[0]; // last 60 one-second speed samples, 0..1
    public List<AppUse> apps = new ArrayList<>();
    public int tab = 0;                   // 0 today, 1 month
    public boolean usageAccess, activityOk, notifOk, locOk, installOk, battOk;
    public boolean alertData = true, alertBatt = true, alertStorage = true;
    public int battAt = 90;               // the battery alert level he picked
    public int refreshMin = 1;            // widget refresh interval he picked, in minutes
    public Object logo;                   // the app's own icon, a Bitmap on Android
    public int updateBanner = 0;          // 0 hidden, 1 newer version, 2 downloading, 3 ready, 4 failed
    public int updatePct = 0;

    public String memCleaner = "";       // resolved HyperOS cleaner component, empty when the phone has none
    public boolean liveWidget;           // widget live mode switch
    public boolean overlayOn;            // floating speed pill switch
    public boolean overlayOk;            // draw-over-other-apps grant
    public boolean exactOk;              // exact alarm grant, so the widget updates on time
    public String installedVersion = "";
    public boolean updateEnabled;
    public int updateState;              // 0 idle, 1 checking, 2 newer, 3 downloading, 4 ready, 5 error, 6 latest
    public String updateStatus = "";

    public static class AppUse {
        public String name = "";
        public String pkg = "";
        public long bytes;
        public long lastUsed;
        public long foregroundMs;
        public Object icon;              // the app's own icon, a Bitmap on Android
        public int color = Theme.RAM;
        public AppUse(String n, long b, long l) { name = n; bytes = b; lastUsed = l; }
        public AppUse(String n, String p, long b, long l) { name = n; pkg = p; bytes = b; lastUsed = l; }
    }
}
