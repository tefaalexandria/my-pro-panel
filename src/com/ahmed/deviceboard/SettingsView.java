package com.ahmed.deviceboard;

import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;

import com.ahmed.deviceboard.draw.SettingsLayout;
import com.ahmed.deviceboard.draw.Snap;

public class SettingsView extends View {

    public interface Listener {
        void onBack();
        void onSwitch(int index, boolean on);
        void onLive(boolean on);
        void onOverlay(boolean on);
        void onBattAt();
        void onRefreshMin();
        void onAbout();
        void onPermission(int index);
        void onUpdate();
    }

    private Snap snap = new Snap();
    private SettingsLayout.Hit hit;
    private Listener listener;
    private final float density;

    public SettingsView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    }

    public void setSnap(Snap s) {
        snap = s;
        requestLayout();
        invalidate();
    }

    public Snap snap() { return snap; }

    public void setListener(Listener l) { listener = l; }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        if (w <= 0) w = getResources().getDisplayMetrics().widthPixels;
        int h = (int) Math.ceil(SettingsLayout.height(snap, w, density));
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas canvas) {
        CanvasPainter p = new CanvasPainter(canvas, getWidth(), getHeight());
        hit = SettingsLayout.draw(p, snap, getWidth(), density);
    }

    private static boolean in(float[] r, float x, float y) {
        return r != null && x >= r[0] && x <= r[2] && y >= r[1] && y <= r[3];
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() != MotionEvent.ACTION_UP) return true;
        if (hit == null || listener == null) return true;
        float x = e.getX(), y = e.getY();
        if (in(hit.back, x, y)) { listener.onBack(); return true; }
        for (int i = 0; i < hit.switches.length; i++) {
            if (in(hit.switches[i], x, y)) {
                boolean now = i == 0 ? snap.alertData : (i == 1 ? snap.alertBatt : snap.alertStorage);
                listener.onSwitch(i, !now);
                return true;
            }
        }
        if (in(hit.liveSwitch, x, y)) { listener.onLive(!snap.liveWidget); return true; }
        if (in(hit.overlaySwitch, x, y)) { listener.onOverlay(!snap.overlayOn); return true; }
        if (in(hit.battValue, x, y)) { listener.onBattAt(); return true; }
        if (in(hit.refresh, x, y)) { listener.onRefreshMin(); return true; }
        if (in(hit.about, x, y)) { listener.onAbout(); return true; }
        for (int i = 0; i < hit.permRows.length; i++) {
            if (in(hit.permRows[i], x, y)) { listener.onPermission(i); return true; }
        }
        if (in(hit.updateButton, x, y)) { listener.onUpdate(); return true; }
        return true;
    }
}
