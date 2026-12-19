package com.ahmed.deviceboard;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.widget.RemoteViews;

import com.ahmed.deviceboard.draw.Snap;
import com.ahmed.deviceboard.draw.WidgetLayout;

public class WidgetPusher {

    static final int[] VIEWS = {R.id.wc0, R.id.wc1, R.id.wc2, R.id.wc3, R.id.wc4, R.id.wc5, R.id.wc6};
    static final long STALE_MS = 10 * 60 * 1000L;   // older than this and the widget says when, not what

    public static void push(Context c, Snap s) {
        AppWidgetManager awm = AppWidgetManager.getInstance(c);
        ComponentName cn = new ComponentName(c, DashWidgetProvider.class);
        int[] ids;
        try {
            ids = awm.getAppWidgetIds(cn);
        } catch (Exception e) {
            return;
        }
        if (ids == null || ids.length == 0) return;
        float density = c.getResources().getDisplayMetrics().density;
        prepareStamp(s);

        for (int id : ids) {
            try {
                // fill the cell area the launcher actually gave us, whatever size that is
                Bundle o = awm.getAppWidgetOptions(id);
                int wDp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
                if (wDp <= 0) wDp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0);
                if (wDp <= 0) wDp = 250;
                int hDp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0);
                if (hDp <= 0) hDp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
                if (hDp <= 0) hDp = 120;
                int wpx = Math.max(300, Math.min((int) (wDp * density), 2200));
                int hpx = Math.max(150, Math.min((int) (hDp * density), 1800));
                // one RemoteViews carries all seven tiles, so keep the whole set under the binder limit
                long px = (long) wpx * hpx;
                if (px > 480000L) {
                    double k = Math.sqrt(480000.0 / px);
                    wpx = Math.max(280, (int) (wpx * k));
                    hpx = Math.max(140, (int) (hpx * k));
                }

                float[][] cells = WidgetLayout.cells(wpx, hpx, density);
                RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_root);
                for (int i = 0; i < cells.length; i++) {
                    float[] r = cells[i];
                    int cw = Math.max(1, (int) (r[2] - r[0]));
                    int ch = Math.max(1, (int) (r[3] - r[1]));
                    Bitmap bmp = Bitmap.createBitmap(cw, ch, Bitmap.Config.RGB_565);
                    Canvas cv = new Canvas(bmp);
                    WidgetLayout.drawCell(new CanvasPainter(cv, cw, ch), s, i, cw, ch, density);
                    rv.setImageViewBitmap(VIEWS[i], bmp);
                    rv.setOnClickPendingIntent(VIEWS[i], intent(c, WidgetLayout.KEYS[i], 10 + i));
                }
                rv.setOnClickPendingIntent(R.id.wroot, intent(c, null, 0));
                awm.updateAppWidget(id, rv);
            } catch (Throwable ignore) {
            }
        }
    }

    /** a tap refreshes the widget first, then opens the app on that card */
    private static PendingIntent intent(Context c, String card, int code) {
        Intent i = new Intent(c, RefreshReceiver.class);
        if (card != null) i.putExtra("card", card);
        return PendingIntent.getBroadcast(c, code, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** how old the reading is, and that moment written out, before any tile is drawn */
    public static void prepareStamp(Snap s) {
        long now = System.currentTimeMillis();
        long at = s.stampMs > 0 ? s.stampMs : now;
        s.stale = now - at > STALE_MS;
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(at);
        int h = c.get(java.util.Calendar.HOUR_OF_DAY), m = c.get(java.util.Calendar.MINUTE);
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        s.stampTime = h12 + ":" + String.format(java.util.Locale.US, "%02d", m) + (h < 12 ? " ص" : " م");
    }
}
