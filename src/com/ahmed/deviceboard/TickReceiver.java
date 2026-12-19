package com.ahmed.deviceboard;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class TickReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Refresher.runAsync(c);
    }
}
