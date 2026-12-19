package com.ahmed.deviceboard;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;

import java.util.Calendar;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Steps today, accumulated from the hardware step counter across reads. */
public class Steps {

    public static boolean hasPermission(Context c) {
        if (Build.VERSION.SDK_INT < 29) return true;
        return c.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED;
    }

    private static int readCounter(Context c) {
        SensorManager sm = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        if (sm == null) return -1;
        Sensor sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        if (sensor == null) return -1;
        final CountDownLatch latch = new CountDownLatch(1);
        final float[] out = new float[]{-1};
        SensorEventListener l = new SensorEventListener() {
            @Override public void onSensorChanged(SensorEvent e) {
                out[0] = e.values[0];
                latch.countDown();
            }
            @Override public void onAccuracyChanged(Sensor s, int acc) { }
        };
        try {
            sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_NORMAL);
            latch.await(700, TimeUnit.MILLISECONDS);
        } catch (Exception ignore) {
        } finally {
            try { sm.unregisterListener(l); } catch (Exception ignore) { }
        }
        return out[0] < 0 ? -1 : Math.round(out[0]);
    }

    /** -1 when the sensor or the permission is missing */
    public static int today(Context c, Prefs p) {
        if (!hasPermission(c)) return -1;
        int counter = readCounter(c);
        if (counter < 0) return p.stepsToday() < 0 ? -1 : p.stepsToday();
        Calendar cal = Calendar.getInstance();
        int day = cal.get(Calendar.DAY_OF_YEAR) + cal.get(Calendar.YEAR) * 1000;
        int storedDay = p.stepsDay();
        int today = p.stepsToday();
        long last = p.stepsCounter();
        int delta = 0;
        if (last >= 0 && counter >= last) {
            delta = (int) Math.min(200000, counter - last);
        }
        if (storedDay != day || today < 0) today = 0;
        today += delta;
        p.setSteps(today, counter, day);
        p.putStepsDay(day, today);
        return today;
    }
}
