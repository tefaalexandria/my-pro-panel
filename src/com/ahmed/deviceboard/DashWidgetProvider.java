package com.ahmed.deviceboard;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

public class DashWidgetProvider extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        Refresher.runAsync(c);
    }

    /** resized: redraw at the new cell size straight away */
    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id,
                                                    android.os.Bundle newOptions) {
        Refresher.runAsync(c);
    }

    @Override public void onEnabled(Context c) {
        AlarmScheduler.schedule(c);
        Refresher.runAsync(c);
    }

    @Override public void onDisabled(Context c) {
        AlarmScheduler.cancel(c);
    }
}
