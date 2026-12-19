package com.ahmed.deviceboard;

import android.content.Context;

import com.ahmed.deviceboard.draw.Snap;

import java.util.ArrayList;
import java.util.List;

/** Everything one refresh does. The next refresh is armed first, so no step here can ever stop the chain. */
public class Refresher {

    public static void run(Context c) {
        Context app = c.getApplicationContext();
        AlarmScheduler.schedule(app);
        Prefs p = new Prefs(app);
        try { if (Weather.stale(p)) Weather.refresh(app); } catch (Throwable ignore) { }
        try {
            // two reads a second apart, so the widget carries a real rate rather than an unknown one
            NetRate.sample();
            Thread.sleep(1000);
            NetRate.sample();
        } catch (Throwable ignore) { }
        Snap s;
        try {
            s = new Collector(app).collect(0);
        } catch (Throwable t) {
            return;                     // no reading at all: keep the old one, the alarm is already armed
        }
        try { WidgetPusher.push(app, s); } catch (Throwable ignore) { }
        List<Snap.AppUse> apps = new ArrayList<>();
        try { apps = DataUsage.perApp(app, DataUsage.startOfToday(), System.currentTimeMillis(), 8); }
        catch (Throwable ignore) { }
        try { Alerts.check(app, s, apps); } catch (Throwable ignore) { }
        try { BatteryWatchService.sync(app); } catch (Throwable ignore) { }
    }

    public static void runAsync(final Context c) {
        new Thread(new Runnable() {
            @Override public void run() {
                try { Refresher.run(c); } catch (Throwable ignore) { }
            }
        }).start();
    }
}
