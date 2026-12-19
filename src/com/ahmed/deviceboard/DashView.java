package com.ahmed.deviceboard;

import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;

import com.ahmed.deviceboard.draw.ScreenLayout;
import com.ahmed.deviceboard.draw.Snap;

public class DashView extends View {

    public interface Listener {
        void onTab(int tab);
        void onCard(int index);
        void onAppRow(int index);
        void onAppChip(int index);
        void onCleaner();
        void onGear();
        void onBanner();
    }

    private Snap snap = new Snap();
    private ScreenLayout.Hit hit;
    private Listener listener;
    private final float density;
    /** the panel height the grid has to fill; the parent sets it from the real window */
    private float viewport;

    public DashView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        viewport = 873 * density;
        setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    }

    public void setViewport(float px) {
        if (px > 0) viewport = px;
    }

    public void setSnap(Snap s) {
        snap = s;
        requestLayout();
        invalidate();
    }

    public Snap snap() { return snap; }

    public float dataTop() { return hit == null ? -1 : hit.dataTop; }

    public void setListener(Listener l) { listener = l; }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        if (w <= 0) w = getResources().getDisplayMetrics().widthPixels;
        int h = (int) Math.ceil(ScreenLayout.height(snap, w, density, viewport));
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas canvas) {
        CanvasPainter p = new CanvasPainter(canvas, getWidth(), getHeight());
        hit = ScreenLayout.draw(p, snap, getWidth(), density, viewport);
    }

    private static boolean in(float[] r, float x, float y) {
        return r != null && x >= r[0] && x <= r[2] && y >= r[1] && y <= r[3];
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() != MotionEvent.ACTION_UP) return true;
        if (hit == null || listener == null) return true;
        float x = e.getX(), y = e.getY();
        if (in(hit.todayTab, x, y)) { listener.onTab(0); return true; }
        if (in(hit.monthTab, x, y)) { listener.onTab(1); return true; }
        if (in(hit.gear, x, y)) { listener.onGear(); return true; }
        if (in(hit.banner, x, y)) { listener.onBanner(); return true; }
        if (in(hit.cleaner, x, y)) { listener.onCleaner(); return true; }
        for (int i = 0; i < hit.cards.length; i++) {
            if (in(hit.cards[i], x, y)) { listener.onCard(i); return true; }
        }
        for (int i = 0; i < hit.appChips.length; i++) {
            if (in(hit.appChips[i], x, y)) { listener.onAppChip(i); return true; }
        }
        for (int i = 0; i < hit.appRows.length; i++) {
            if (in(hit.appRows[i], x, y)) { listener.onAppRow(i); return true; }
        }
        return true;
    }
}
