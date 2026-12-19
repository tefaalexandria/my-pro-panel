package com.ahmed.deviceboard;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * The widget's heartbeat. Exact where the phone allows it, allow-while-idle otherwise, and it always
 * re-arms - a refresh that never comes back is worse than a late one.
 */
public class AlarmScheduler {
    private static final int REQ = 1001;
    public static final long EVERY = 5 * 60 * 1000L;

    private static PendingIntent pi(Context c) {
        Intent i = new Intent(c, TickReceiver.class);
        return PendingIntent.getBroadcast(c, REQ, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    public static void schedule(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            PendingIntent p = pi(c);
            long every = new Prefs(c).refreshMin() * 60000L;
            long at = System.currentTimeMillis() + every;
            boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
            if (exact) {
                try {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
                    return;
                } catch (SecurityException ignore) { }
            }
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        } catch (Throwable ignore) { }
    }

    public static void cancel(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            am.cancel(pi(c));
        } catch (Throwable ignore) { }
    }
}
