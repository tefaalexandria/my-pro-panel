package com.ahmed.deviceboard;

/**
 * The battery alert at the level he chose. One alert per charge session: it re-arms when the charger is
 * unplugged or the level falls back below the threshold, so it never repeats every second.
 */
public class BatteryChime {

    public static final int MIN = 50, MAX = 100, DEFAULT = 90;

    /** true when this reading is the one that should fire */
    public static boolean step(Prefs p, int level, boolean charging, int threshold) {
        if (level < 0) return false;
        int last = p.raw().getInt("chg_last", -1);
        boolean active = p.raw().getBoolean("chg_active", false);
        boolean fired = p.raw().getBoolean("chg_fired", false);
        boolean ring = false;

        if (!charging) {
            active = false;
            fired = false;                  // unplugged: the next charge session may alert again
        } else {
            if (!active) {
                active = true;
                fired = false;
            }
            if (level < threshold) fired = false;   // dropped back under the line: armed again
            if (!fired && level >= threshold) {
                ring = true;
                fired = true;
            }
        }
        p.raw().edit()
                .putInt("chg_last", level)
                .putBoolean("chg_active", active)
                .putBoolean("chg_fired", fired)
                .apply();
        return ring;
    }
}
