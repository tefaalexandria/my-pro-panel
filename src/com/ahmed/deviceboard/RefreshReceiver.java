package com.ahmed.deviceboard;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * A tap on the widget, and the wake-ups we can get: ask for one fresh reading now, then open the app
 * on the card he tapped. A widget tap is user interaction, so starting the screen from here is allowed.
 */
public class RefreshReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Refresher.runAsync(c);
        String card = i == null ? null : i.getStringExtra("card");
        try {
            Intent open = new Intent(c, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            if (card != null && !card.isEmpty()) open.putExtra("card", card);
            c.startActivity(open);
        } catch (Throwable ignore) { }
    }
}
