package com.ahmed.deviceboard;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.LocationManager;
import android.os.Build;

import java.util.List;
import java.util.Locale;

/** The phone's own position for the weather card, coarse is enough. */
public class Where {

    public static final double FALLBACK_LAT = 31.2001, FALLBACK_LON = 29.9187;
    public static final String FALLBACK_NAME = "الإسكندرية";
    private static final long FIX_TTL = 30 * 60 * 1000L;
    private static final long NAME_TTL = 7 * 24 * 60 * 60 * 1000L;

    public static boolean allowed(Context c) {
        if (Build.VERSION.SDK_INT < 23) return true;
        return c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /** true when the stored coordinates changed */
    public static boolean fix(Context c, Prefs p) {
        if (!allowed(c)) return false;
        android.location.Location best = null;
        try {
            LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
            String[] provs = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER};
            for (String prov : provs) {
                android.location.Location l = null;
                try { l = lm.getLastKnownLocation(prov); } catch (Exception ignore) { }
                if (l == null) continue;
                if (best == null || l.getTime() > best.getTime()) best = l;
            }
        } catch (Exception ignore) { }
        if (best == null) return false;
        boolean moved = Math.abs(best.getLatitude() - p.locLat()) > 0.01
                || Math.abs(best.getLongitude() - p.locLon()) > 0.01;
        p.setLoc(best.getLatitude(), best.getLongitude());
        if (moved || p.place().isEmpty() || System.currentTimeMillis() - p.placeTs() > NAME_TTL) {
            String name = name(c, best.getLatitude(), best.getLongitude());
            if (!name.isEmpty()) p.setPlace(name);
        }
        return moved;
    }

    private static String name(Context c, double lat, double lon) {
        try {
            if (!Geocoder.isPresent()) return "";
            Geocoder g = new Geocoder(c, new Locale("ar"));
            List<Address> list = g.getFromLocation(lat, lon, 1);
            if (list == null || list.isEmpty()) return "";
            Address a = list.get(0);
            String s = a.getLocality();
            if (s == null || s.isEmpty()) s = a.getSubAdminArea();
            if (s == null || s.isEmpty()) s = a.getAdminArea();
            if (s == null) return "";
            return s.trim();
        } catch (Exception e) {
            return "";
        }
    }

    public static boolean fixStale(Prefs p) {
        return System.currentTimeMillis() - p.locTs() > FIX_TTL;
    }

    public static double lat(Prefs p) { return p.locLat() == 0 && p.locLon() == 0 ? FALLBACK_LAT : p.locLat(); }
    public static double lon(Prefs p) { return p.locLat() == 0 && p.locLon() == 0 ? FALLBACK_LON : p.locLon(); }
    public static String place(Prefs p) { return p.place().isEmpty() ? FALLBACK_NAME : p.place(); }
}
