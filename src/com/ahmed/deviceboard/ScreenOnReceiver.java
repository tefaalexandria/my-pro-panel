package com.ahmed.deviceboard;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Screen on and unlocked are the moments the widget is actually looked at, so that is when it gets a
 * fresh reading. Registered by whichever service is running, and throttled so unlocking repeatedly
 * does not turn into a refresh loop.
 */
public class ScreenOnReceiver extends BroadcastReceiver {

    private static final long MIN_GAP = 20000L;
    private static long last;

    @Override public void onReceive(Context c, Intent i) {
        long now = System.currentTimeMillis();
        if (now - last < MIN_GAP) return;
        last = now;
        Refresher.runAsync(c);
    }

    public static android.content.IntentFilter filter() {
        android.content.IntentFilter f = new android.content.IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_USER_PRESENT);
        return f;
    }
}
