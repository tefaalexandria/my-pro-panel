package com.ahmed.deviceboard;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Every unlock refreshes the widget, so it stays current on HyperOS. */
public class UnlockReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Refresher.runAsync(c);
    }
}
