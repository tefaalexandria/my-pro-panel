package com.ahmed.deviceboard;

import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;

import com.ahmed.deviceboard.draw.Detail;
import com.ahmed.deviceboard.draw.DetailLayout;

public class DetailView extends View {
    public interface Listener {
        void onAction();
        void onApp(String pkg);
    }

    private Detail detail = new Detail();
    private DetailLayout.Hit hit;
    private Listener listener;
    private final float density;

    public DetailView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    }

    public void setListener(Listener l) { listener = l; }

    private static boolean in(float[] r, float x, float y) {
        return r != null && x >= r[0] && x <= r[2] && y >= r[1] && y <= r[3];
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() != MotionEvent.ACTION_UP || hit == null || listener == null) return true;
        float x = e.getX(), y = e.getY();
        if (in(hit.action, x, y)) { listener.onAction(); return true; }
        for (int i = 0; i < hit.appButtons.length; i++) {
            if (in(hit.appButtons[i], x, y) || in(hit.appRows[i], x, y)) {
                listener.onApp(detail.appRows.get(i).pkg);
                return true;
            }
        }
        return true;
    }

    public void setDetail(Detail d) {
        detail = d == null ? new Detail() : d;
        requestLayout();
        invalidate();
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        if (w <= 0) w = getResources().getDisplayMetrics().widthPixels;
        setMeasuredDimension(w, (int) Math.ceil(DetailLayout.height(detail, w, density)));
    }

    @Override protected void onDraw(Canvas canvas) {
        hit = DetailLayout.draw(new CanvasPainter(canvas, getWidth(), getHeight()), detail, getWidth(), density);
    }
}
