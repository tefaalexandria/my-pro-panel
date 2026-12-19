package com.ahmed.deviceboard;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager;
import android.provider.Settings;

import com.ahmed.deviceboard.draw.Fmt;
import com.ahmed.deviceboard.draw.Snap;
import com.ahmed.deviceboard.draw.SpeedBadge;

/**
 * Live mode: one sampler every second while the screen is on. That single rate feeds the card, the
 * notification and the widget, and it drives the floating pill when it is switched on.
 */
public class LiveService extends Service {

    public static final String CH = "live";
    public static volatile boolean running;
    public static final int ID = 21;
    private static final long SAMPLE = 1000L;      // the rate needs two reads a second apart
    private static final long PUSH = 5000L;        // how often the widget itself is redrawn

    private static LiveService instance;

    private final Handler handler = new Handler();
    private final java.util.concurrent.ExecutorService exec = java.util.concurrent.Executors.newSingleThreadExecutor();
    private Collector collector;
    private volatile boolean screenOn = true;
    private String lastLine = "";
    private Overlay overlay;
    private double rate = -1;

    /** one second, one rate: this is the only place the counter is read */
    private final Runnable sampler = new Runnable() {
        @Override public void run() {
            try {
                NetRate.Sample n = NetRate.sample();
                if (n.valid) show(n.downBps);
            } catch (Throwable ignore) { }
            if (screenOn) handler.postDelayed(this, SAMPLE);
        }
    };

    private final Runnable pusher = new Runnable() {
        @Override public void run() {
            exec.execute(new Runnable() {
                @Override public void run() {
                    try {
                        final Snap s = collector.collect(120);
                        WidgetPusher.push(LiveService.this, s);
                        handler.post(new Runnable() {
                            @Override public void run() { show(s.downBps); }
                        });
                    } catch (Throwable ignore) { }
                }
            });
            handler.postDelayed(this, PUSH);
        }
    };

    private final ScreenOnReceiver screenWake = new ScreenOnReceiver();

    private final BroadcastReceiver screen = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            boolean on = Intent.ACTION_SCREEN_ON.equals(i.getAction());
            if (on == screenOn) return;
            screenOn = on;
            handler.removeCallbacks(sampler);
            if (on) handler.post(sampler);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        instance = this;
        collector = new Collector(this);
        channel();
        startForeground(ID, build(-1));
        running = true;
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            screenOn = pm == null || pm.isInteractive();
        } catch (Throwable ignore) { }
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_SCREEN_OFF);
        try { registerReceiver(screen, f); } catch (Throwable ignore) { }
        try { registerReceiver(screenWake, ScreenOnReceiver.filter()); } catch (Throwable ignore) { }
        handler.post(pusher);
        if (screenOn) handler.post(sampler);
        syncOverlay();
    }

    @Override public int onStartCommand(Intent i, int flags, int startId) {
        syncOverlay();          // the grant or the switch may have changed while we were running
        return START_STICKY;
    }

    @Override public void onDestroy() {
        running = false;
        if (instance == this) instance = null;
        if (overlay != null) { overlay.hide(); overlay = null; }
        handler.removeCallbacks(sampler);
        handler.removeCallbacks(pusher);
        try { unregisterReceiver(screen); } catch (Throwable ignore) { }
        try { unregisterReceiver(screenWake); } catch (Throwable ignore) { }
        exec.shutdownNow();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }

    /** the settings screen calls this after the grant screen comes back */
    public static void refreshOverlay() {
        LiveService s = instance;
        if (s != null) s.syncOverlay();
    }

    /** the pill exists only when it is switched on and the grant is held; otherwise it is simply absent */
    private void syncOverlay() {
        boolean want;
        try {
            want = new Prefs(this).overlay() && Settings.canDrawOverlays(this);
        } catch (Throwable t) {
            want = false;
        }
        if (want && overlay == null) {
            overlay = new Overlay(this, new Runnable() {
                @Override public void run() { syncOverlay(); }
            });
            overlay.setRate(rate);
            overlay.show();
        } else if (!want && overlay != null) {
            overlay.hide();
            overlay = null;
        }
    }

    /** "السرعة 12 Mbps", or "السرعة -- Mbps" until a real interval has been measured */
    public static String rateLine(double bps) {
        return "السرعة " + Fmt.speedNum(bps) + " Mbps";
    }

    private void channel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CH) != null) return;
        NotificationChannel ch = new NotificationChannel(CH, "تحديث حي", NotificationManager.IMPORTANCE_LOW);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    /** the speed as the large icon: the same badge the floating pill and the card are drawn from */
    private Bitmap speedIcon(double bps) {
        int size = Math.max(96, Math.round(64 * getResources().getDisplayMetrics().density));
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        SpeedBadge.draw(new CanvasPainter(cv, size, size), 0, 0, size, bps);
        return bmp;
    }

    private Notification build(double bps) {
        PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = new Notification.Builder(this, CH)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(rateLine(bps))
                .setContentText("تحديث حي")
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true);
        try { b.setLargeIcon(Icon.createWithBitmap(speedIcon(bps))); } catch (Throwable ignore) { }
        return b.build();
    }

    private void show(double bps) {
        rate = bps;
        if (overlay != null) overlay.setRate(bps);
        String line = rateLine(bps);
        if (line.equals(lastLine)) return;
        lastLine = line;
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.notify(ID, build(bps));
        } catch (Throwable ignore) { }
    }
}
