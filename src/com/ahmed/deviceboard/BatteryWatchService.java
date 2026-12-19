package com.ahmed.deviceboard;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.IBinder;

/**
 * Watches the battery whenever the alert switch is on, so the alert fires whether or not the app is
 * open. One alert per charge session, at the level he set, and the notification stays in the shade
 * until he dismisses it himself.
 */
public class BatteryWatchService extends Service {

    public static final String CH = "batt_watch";
    public static final int ID = 22;
    public static volatile boolean running;

    private final ScreenOnReceiver screenOn = new ScreenOnReceiver();

    private final BroadcastReceiver battery = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            handle(i);
        }
    };

    public static void sync(Context c) {
        boolean want = new Prefs(c).alertBatt();
        try {
            if (want && !running) c.startForegroundService(new Intent(c, BatteryWatchService.class));
            else if (!want && running) c.stopService(new Intent(c, BatteryWatchService.class));
        } catch (Throwable ignore) { }
    }

    @Override public void onCreate() {
        super.onCreate();
        running = true;
        channel();
        int level = -1;
        boolean charging = false;
        try {
            Intent now = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (now != null) {
                level = pct(now);
                charging = charging(now);
            }
        } catch (Throwable ignore) { }
        startForeground(ID, build(level, charging));
        try {
            registerReceiver(battery, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        } catch (Throwable ignore) { }
        try {
            registerReceiver(screenOn, ScreenOnReceiver.filter());
        } catch (Throwable ignore) { }
        if (level >= 0) watch(level, charging);
    }

    @Override public int onStartCommand(Intent i, int flags, int startId) { return START_STICKY; }

    @Override public void onDestroy() {
        running = false;
        try { unregisterReceiver(battery); } catch (Throwable ignore) { }
        try { unregisterReceiver(screenOn); } catch (Throwable ignore) { }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }

    private void handle(Intent i) {
        int level = pct(i);
        boolean charging = charging(i);
        if (level < 0) return;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        try { nm.notify(ID, build(level, charging)); } catch (Throwable ignore) { }
        watch(level, charging);
    }

    private void watch(int level, boolean charging) {
        Prefs p = new Prefs(this);
        if (!p.alertBatt()) return;
        if (BatteryChime.step(p, level, charging, p.battThreshold())) {
            Alerts.batteryReached(this, level, p.battThreshold());
        }
    }

    static int pct(Intent i) {
        try {
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (level < 0 || scale <= 0) return -1;
            return Math.round(level * 100f / scale);
        } catch (Throwable t) {
            return -1;
        }
    }

    static boolean charging(Intent i) {
        try {
            return i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        } catch (Throwable t) {
            return false;
        }
    }

    private void channel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CH) != null) return;
        NotificationChannel ch = new NotificationChannel(CH, "مراقبة البطارية", NotificationManager.IMPORTANCE_MIN);
        ch.setShowBadge(false);
        ch.setSound(null, null);
        nm.createNotificationChannel(ch);
    }

    private Notification build(int level, boolean charging) {
        PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        int at = new Prefs(this).battThreshold();
        String text = (level >= 0 ? level + "%" : "--") + " • " + (charging ? "بتشحن" : "مش بتشحن") + " • تنبيه عند " + at + "%";
        return new Notification.Builder(this, CH)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("مراقبة البطارية")
                .setContentText(text)
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .build();
    }
}
