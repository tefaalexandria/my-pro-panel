package com.ahmed.deviceboard;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("dash", Context.MODE_PRIVATE);
    }

    public SharedPreferences raw() { return sp; }

    public int battThreshold() { return sp.getInt("batt_at", BatteryChime.DEFAULT); }
    public void setBattThreshold(int v) {
        sp.edit().putInt("batt_at", Math.max(BatteryChime.MIN, Math.min(BatteryChime.MAX, v))).apply();
    }

    public boolean alertData() { return sp.getBoolean("alert_data", true); }
    public boolean alertBatt() { return sp.getBoolean("alert_batt", true); }
    public boolean alertStor() { return sp.getBoolean("alert_stor", true); }
    public void setAlert(int i, boolean v) {
        sp.edit().putBoolean(i == 0 ? "alert_data" : (i == 1 ? "alert_batt" : "alert_stor"), v).apply();
    }

    public long weatherTs() { return sp.getLong("w_ts", 0); }
    public float weatherTemp() { return sp.getFloat("w_temp", -99); }
    public int weatherCode() { return sp.getInt("w_code", -1); }
    public void setWeather(float t, int code) {
        sp.edit().putLong("w_ts", System.currentTimeMillis()).putFloat("w_temp", t).putInt("w_code", code).apply();
    }

    /** cpu sparkline, newest last */
    public float[] spark() {
        String s = sp.getString("spark", "");
        if (s.isEmpty()) return new float[0];
        String[] p = s.split(",");
        float[] out = new float[p.length];
        for (int i = 0; i < p.length; i++) {
            try { out[i] = Float.parseFloat(p[i]); } catch (Exception e) { out[i] = 0; }
        }
        return out;
    }

    public void addSpark(float v) {
        float[] cur = spark();
        int keep = 24;
        float[] next = new float[Math.min(keep, cur.length + 1)];
        int start = Math.max(0, cur.length + 1 - keep);
        int j = 0;
        for (int i = start; i < cur.length; i++) next[j++] = cur[i];
        next[j] = Math.max(0, Math.min(100, v));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < next.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(Math.round(next[i]));
        }
        sp.edit().putString("spark", sb.toString()).apply();
    }

    // steps bookkeeping
    public long stepsCounter() { return sp.getLong("step_counter", -1); }
    public int stepsToday() { return sp.getInt("step_today", -1); }
    public int stepsDay() { return sp.getInt("step_day", -1); }

    public void setSteps(int today, long counter, int day) {
        sp.edit().putInt("step_today", today).putLong("step_counter", counter).putInt("step_day", day).apply();
    }

    // alert cooldowns
    public long lastAlert(String key) { return sp.getLong("al_" + key, 0); }
    public void setLastAlert(String key, long ts) { sp.edit().putLong("al_" + key, ts).apply(); }
    public String alertedApps() { return sp.getString("al_apps", ""); }
    public void setAlertedApps(String v) { sp.edit().putString("al_apps", v).apply(); }
    public int dataThresholdMb() { return sp.getInt("data_mb", 300); }

    // live widget mode
    public boolean liveWidget() { return sp.getBoolean("live_widget", false); }
    public void setLiveWidget(boolean v) { sp.edit().putBoolean("live_widget", v).apply(); }
    public boolean liveInit() { return sp.getBoolean("live_init", false); }
    public void setLiveInit() { sp.edit().putBoolean("live_init", true).apply(); }

    // how often the widget refreshes, in minutes
    public int refreshMin() { return sp.getInt("refresh_min", 1); }
    public void setRefreshMin(int v) { sp.edit().putInt("refresh_min", v <= 1 ? 1 : 5).apply(); }

    // the floating speed pill
    public boolean overlay() { return sp.getBoolean("overlay", false); }
    public void setOverlay(boolean v) { sp.edit().putBoolean("overlay", v).apply(); }
    public int overlayEdge() { return sp.getInt("overlay_edge", 1); }
    public float overlayY() { return sp.getFloat("overlay_y", -1f); }
    public void setOverlayPlace(int edge, float yRatio) {
        sp.edit().putInt("overlay_edge", edge).putFloat("overlay_y", yRatio).apply();
    }

    // battery detail
    public long unplugTs() { return sp.getLong("unplug_ts", 0); }
    public void setUnplugTs(long ts) { sp.edit().putLong("unplug_ts", ts).apply(); }

    /** battery level samples, newest last, one every 10 minutes at most */
    public void addBattSample(int level, long now) {
        long last = sp.getLong("batt_s_ts", 0);
        if (last > 0 && now - last < 600000L) return;
        String csv = sp.getString("batt_s", "");
        String add = String.valueOf(Math.max(0, Math.min(100, level)));
        String next = csv.isEmpty() ? add : csv + "," + add;
        String[] parts = next.split(",");
        if (parts.length > 144) {
            StringBuilder sb = new StringBuilder();
            for (int i = parts.length - 144; i < parts.length; i++) {
                if (sb.length() > 0) sb.append(',');
                sb.append(parts[i]);
            }
            next = sb.toString();
        }
        sp.edit().putString("batt_s", next).putLong("batt_s_ts", now).apply();
    }

    public float[] battHistory() {
        String csv = sp.getString("batt_s", "");
        if (csv.isEmpty()) return new float[0];
        String[] parts = csv.split(",");
        float[] out = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try { out[i] = Float.parseFloat(parts[i]); } catch (Exception e) { out[i] = 0; }
        }
        return out;
    }

    /** steps per day, kept for a week: "day|count;day|count" */
    public void putStepsDay(int day, int count) {
        String csv = sp.getString("step_hist", "");
        StringBuilder sb = new StringBuilder();
        if (!csv.isEmpty()) {
            for (String part : csv.split(";")) {
                if (part.isEmpty()) continue;
                String[] kv = part.split("\\|");
                if (kv.length == 2 && kv[0].equals(String.valueOf(day))) continue;
                sb.append(part).append(';');
            }
        }
        sb.append(day).append('|').append(count);
        String[] parts = sb.toString().split(";");
        StringBuilder keep = new StringBuilder();
        for (int i = Math.max(0, parts.length - 10); i < parts.length; i++) {
            if (keep.length() > 0) keep.append(';');
            keep.append(parts[i]);
        }
        sp.edit().putString("step_hist", keep.toString()).apply();
    }

    public int stepsOn(int day) {
        String csv = sp.getString("step_hist", "");
        if (csv.isEmpty()) return -1;
        for (String part : csv.split(";")) {
            String[] kv = part.split("\\|");
            if (kv.length == 2 && kv[0].equals(String.valueOf(day))) {
                try { return Integer.parseInt(kv[1]); } catch (Exception e) { return -1; }
            }
        }
        return -1;
    }

    // weather forecast: "date|min|max|code;..."
    public String forecast() { return sp.getString("fc", ""); }
    public long forecastTs() { return sp.getLong("fc_ts", 0); }
    public void setForecast(String csv) {
        sp.edit().putString("fc", csv).putLong("fc_ts", System.currentTimeMillis()).apply();
    }

    // where the phone is, for the weather card
    public double locLat() { return Double.longBitsToDouble(sp.getLong("loc_lat", 0)); }
    public double locLon() { return Double.longBitsToDouble(sp.getLong("loc_lon", 0)); }
    public long locTs() { return sp.getLong("loc_ts", 0); }
    public void setLoc(double lat, double lon) {
        sp.edit().putLong("loc_lat", Double.doubleToRawLongBits(lat))
                .putLong("loc_lon", Double.doubleToRawLongBits(lon))
                .putLong("loc_ts", System.currentTimeMillis()).apply();
    }
    public String place() { return sp.getString("place", ""); }
    public long placeTs() { return sp.getLong("place_ts", 0); }
    public void setPlace(String v) {
        sp.edit().putString("place", v).putLong("place_ts", System.currentTimeMillis()).apply();
    }

    // first-run permission pass
    public boolean asked(String what) { return sp.getBoolean("asked_" + what, false); }
    public void setAsked(String what) { sp.edit().putBoolean("asked_" + what, true).apply(); }

    // HyperOS cleaner component, resolved once
    public String cleaner() { return sp.getString("cleaner", ""); }
    public void setCleaner(String v) { sp.edit().putString("cleaner", v).apply(); }
    public boolean cleanerChecked() { return sp.getBoolean("cleaner_chk", false); }
    public void setCleanerChecked() { sp.edit().putBoolean("cleaner_chk", true).apply(); }
}
