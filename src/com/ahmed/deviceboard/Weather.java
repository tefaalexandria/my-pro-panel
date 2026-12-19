package com.ahmed.deviceboard;

import android.content.Context;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/** Open-Meteo: free, no key, works from Egypt. */
public class Weather {
    private static final double LAT = Where.FALLBACK_LAT, LON = Where.FALLBACK_LON;
    public static final long TTL = 30 * 60 * 1000L;

    public static boolean stale(Prefs p) {
        return System.currentTimeMillis() - p.weatherTs() > TTL || p.locTs() > p.weatherTs();
    }

    private static String url(String query, Prefs p) {
        return "https://api.open-meteo.com/v1/forecast?latitude=" + String.format(java.util.Locale.US, "%.4f", Where.lat(p))
                + "&longitude=" + String.format(java.util.Locale.US, "%.4f", Where.lon(p)) + query;
    }

    public static void refresh(Context c) {
        HttpURLConnection conn = null;
        BufferedReader r = null;
        try {
            String u = url("&current=temperature_2m,weather_code&timezone=Africa%2FCairo", new Prefs(c));
            conn = (HttpURLConnection) new URL(u).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("Accept", "application/json");
            r = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            JSONObject o = new JSONObject(sb.toString()).getJSONObject("current");
            float t = (float) o.getDouble("temperature_2m");
            int code = o.optInt("weather_code", -1);
            new Prefs(c).setWeather(t, code);
        } catch (Exception ignore) {
        } finally {
            if (r != null) try { r.close(); } catch (Exception ignore) { }
            if (conn != null) conn.disconnect();
        }
    }

    public static boolean forecastStale(Prefs p) {
        return System.currentTimeMillis() - p.forecastTs() > 60 * 60 * 1000L;
    }

    /** five days of min/max and the same weather codes */
    public static void refreshForecast(Context c) {
        HttpURLConnection conn = null;
        BufferedReader r = null;
        try {
            String u = url("&daily=temperature_2m_max,temperature_2m_min,weather_code&forecast_days=5&timezone=Africa%2FCairo", new Prefs(c));
            conn = (HttpURLConnection) new URL(u).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("Accept", "application/json");
            r = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            JSONObject day = new JSONObject(sb.toString()).getJSONObject("daily");
            org.json.JSONArray dates = day.getJSONArray("time");
            org.json.JSONArray max = day.getJSONArray("temperature_2m_max");
            org.json.JSONArray min = day.getJSONArray("temperature_2m_min");
            org.json.JSONArray code = day.getJSONArray("weather_code");
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < dates.length(); i++) {
                if (out.length() > 0) out.append(';');
                out.append(dates.getString(i)).append('|')
                        .append(Math.round(min.getDouble(i))).append('|')
                        .append(Math.round(max.getDouble(i))).append('|')
                        .append(code.optInt(i, -1));
            }
            new Prefs(c).setForecast(out.toString());
        } catch (Exception ignore) {
        } finally {
            if (r != null) try { r.close(); } catch (Exception ignore) { }
            if (conn != null) conn.disconnect();
        }
    }

    public static String condition(int code) {
        switch (code) {
            case 0: return "صافي";
            case 1: return "صافي غالبًا";
            case 2: return "غائم جزئيًا";
            case 3: return "غائم";
            case 45: case 48: return "شبورة";
            case 51: case 53: case 55: return "رذاذ";
            case 56: case 57: return "رذاذ متجمد";
            case 61: return "مطر خفيف";
            case 63: return "مطر";
            case 65: return "مطر غزير";
            case 66: case 67: return "مطر متجمد";
            case 71: return "ثلج خفيف";
            case 73: return "ثلج";
            case 75: return "ثلج غزير";
            case 77: return "حبيبات ثلج";
            case 80: return "سحب مطر خفيفة";
            case 81: return "سحب مطر";
            case 82: return "سحب مطر غزيرة";
            case 85: case 86: return "سحب ثلج";
            case 95: return "عاصفة رعدية";
            case 96: case 99: return "عاصفة ببرد";
            default: return "";
        }
    }
}
