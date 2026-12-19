package com.ahmed.deviceboard;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import com.ahmed.deviceboard.draw.Fmt;
import com.ahmed.deviceboard.draw.Snap;

import java.util.List;

public class Alerts {
    private static final String CH = "dash";
    private static final String CH_FULL = "batt_alert";
    private static final int ID_DATA = 11, ID_BATT = 12, ID_STOR = 13, ID_CHIME = 14;

    public static boolean canNotify(Context c) {
        if (Build.VERSION.SDK_INT < 33) return true;
        return c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    static void channel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CH) != null) return;
        NotificationChannel ch = new NotificationChannel(CH, "تنبيهات الجهاز", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setShowBadge(true);
        nm.createNotificationChannel(ch);
    }

    /** its own channel, so it sounds even if the general alerts channel was muted */
    static void channelFull(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CH_FULL) != null) return;
        NotificationChannel ch = new NotificationChannel(CH_FULL, "تنبيه البطارية", NotificationManager.IMPORTANCE_HIGH);
        ch.setShowBadge(true);
        ch.setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI,
                new android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
        nm.createNotificationChannel(ch);
    }

    static void postOn(Context c, int id, String title, String body, String channel) {
        if (!canNotify(c)) return;
        channel(c);
        channelFull(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Intent i = new Intent(c, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(c, id, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, channel)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(pi)
                .setAutoCancel(false)
                .setOngoing(false)
                .setOnlyAlertOnce(true)
                .build();
        nm.notify(id, n);
    }

    static void post(Context c, int id, String title, String body) {
        if (!canNotify(c)) return;
        channel(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Intent i = new Intent(c, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(c, id, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, CH)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(pi)
                .setAutoCancel(false)
                .setOngoing(false)
                .build();
        nm.notify(id, n);
    }

    /** the battery reached the level he picked; the notification stays until he dismisses it */
    public static void batteryReached(Context c, int level, int threshold) {
        channelFull(c);
        postOn(c, ID_CHIME, "البطارية " + level + "%", "وصلت " + threshold + "%، اقفل الشاحن", CH_FULL);
    }

    public static void check(Context c, Snap s, List<Snap.AppUse> apps) {
        Prefs p = new Prefs(c);
        long now = System.currentTimeMillis();

        if (p.alertData() && apps != null && !apps.isEmpty()) {
            int limitMb = p.dataThresholdMb();
            String seen = p.alertedApps();
            StringBuilder next = new StringBuilder();
            boolean posted = false;
            for (Snap.AppUse a : apps) {
                long mb = a.bytes / (1024L * 1024L);
                boolean already = seen.contains("|" + a.name + "|");
                if (mb >= limitMb && !already) {
                    if (!posted) {
                        post(c, ID_DATA, "استهلاك بيانات", a.name + " سحب " + Fmt.bytes(a.bytes) + " النهاردة");
                        posted = true;
                    }
                    next.append("|").append(a.name).append("|");
                }
            }
            if (next.length() > 0) p.setAlertedApps(seen + next);
        }

        if (p.alertBatt() && s.batt >= 0 && s.batt <= 15 && !s.charging) {
            if (now - p.lastAlert("batt") > 6 * 3600 * 1000L) {
                post(c, ID_BATT, "البطارية", s.batt + "% - وصّلها بالشاحن");
                p.setLastAlert("batt", now);
            }
        }

        if (BatteryChime.step(p, s.batt, s.charging, p.battThreshold())) {
            batteryReached(c, s.batt, p.battThreshold());
        }

        if (p.alertStor() && s.storTotal > 0) {
            double freeFrac = 1.0 - (double) s.storUsed / s.storTotal;
            if (freeFrac < 0.10 && now - p.lastAlert("stor") > 24 * 3600 * 1000L) {
                post(c, ID_STOR, "التخزين", "فاضل " + Fmt.bytes(s.storTotal - s.storUsed) + " بس");
                p.setLastAlert("stor", now);
            }
        }
    }
}
