package com.ahmed.deviceboard;

import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;

import com.ahmed.deviceboard.draw.AboutLayout;
import com.ahmed.deviceboard.draw.Snap;

public class AboutView extends View {

    public interface Listener {
        void onBack();
        void onPhone();
        void onMail();
        void onRepo();
    }

    private Snap snap = new Snap();
    private AboutLayout.Hit hit;
    private Listener listener;
    private final float density;

    public AboutView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    }

    public void setSnap(Snap s) { snap = s; requestLayout(); invalidate(); }

    public void setListener(Listener l) { listener = l; }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        if (w <= 0) w = getResources().getDisplayMetrics().widthPixels;
        int h = (int) Math.ceil(AboutLayout.height(snap, w, density));
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas canvas) {
        CanvasPainter p = new CanvasPainter(canvas, getWidth(), getHeight());
        hit = AboutLayout.draw(p, snap, getWidth(), density);
    }

    private static boolean in(float[] r, float x, float y) {
        return r != null && x >= r[0] && x <= r[2] && y >= r[1] && y <= r[3];
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() != MotionEvent.ACTION_UP) return true;
        if (hit == null || listener == null) return true;
        float x = e.getX(), y = e.getY();
        if (in(hit.back, x, y)) { listener.onBack(); return true; }
        if (in(hit.phone, x, y)) { listener.onPhone(); return true; }
        if (in(hit.mail, x, y)) { listener.onMail(); return true; }
        if (in(hit.repo, x, y)) { listener.onRepo(); return true; }
        return true;
    }
}
