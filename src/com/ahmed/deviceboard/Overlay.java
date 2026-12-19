package com.ahmed.deviceboard;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;

import com.ahmed.deviceboard.draw.OverlayGeom;
import com.ahmed.deviceboard.draw.OverlayPill;

/**
 * The floating speed pill. Drawn over other apps, dragged to a corner and remembered there, tapped to
 * open the app, held to dismiss. It only exists while the live sampler runs and the grant is held, and
 * it is touchable only where the pill itself is, so taps on the app underneath still land.
 */
public class Overlay {

    private final Context ctx;
    private final Prefs prefs;
    private final WindowManager wm;
    private final float d, margin;
    private final Pill pill;
    private final WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
    private boolean shown;
    private double bps = -1;
    private final Runnable onDismiss;

    public Overlay(Context c, Runnable onDismiss) {
        this.ctx = c.getApplicationContext();
        this.prefs = new Prefs(this.ctx);
        this.wm = (WindowManager) this.ctx.getSystemService(Context.WINDOW_SERVICE);
        this.d = this.ctx.getResources().getDisplayMetrics().density;
        this.margin = 8 * d;
        this.onDismiss = onDismiss;
        this.pill = new Pill();

        lp.width = Math.round(OverlayPill.W_DP * d);
        lp.height = Math.round(OverlayPill.H_DP * d);
        lp.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        lp.format = PixelFormat.TRANSLUCENT;
        lp.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
        lp.gravity = Gravity.TOP | Gravity.START;
        int[] p = home();
        lp.x = p[0];
        lp.y = p[1];
    }

    private float screenW() { return ctx.getResources().getDisplayMetrics().widthPixels; }
    private float screenH() { return ctx.getResources().getDisplayMetrics().heightPixels; }

    /** the remembered corner, or the right edge a third of the way down the first time */
    private int[] home() {
        float w = lp.width, h = lp.height;
        int edge = prefs.overlayEdge();
        float ratio = prefs.overlayY();
        if (ratio < 0) ratio = 0.34f;
        float x = edge == OverlayGeom.LEFT ? margin : screenW() - w - margin;
        float y = OverlayGeom.clamp(ratio * screenH(), margin, Math.max(margin, screenH() - h - margin));
        return new int[]{Math.round(x), Math.round(y)};
    }

    public void show() {
        if (shown) return;
        try {
            wm.addView(pill, lp);
            shown = true;
        } catch (Throwable ignore) { }
    }

    public void hide() {
        if (!shown) return;
        try { wm.removeView(pill); } catch (Throwable ignore) { }
        shown = false;
    }

    /** the one-second rate, -1 until a real interval has been measured */
    public void setRate(double v) {
        if (v == bps) return;
        bps = v;
        pill.invalidate();
    }

    private void place(float x, float y) {
        lp.x = Math.round(x);
        lp.y = Math.round(y);
        if (shown) {
            try { wm.updateViewLayout(pill, lp); } catch (Throwable ignore) { }
        }
    }

    /** drop: snap to the nearer edge and keep that corner for next time */
    private void drop() {
        float[] s = OverlayGeom.snap(lp.x, lp.y, lp.width, lp.height, screenW(), screenH(), margin);
        place(s[0], s[1]);
        prefs.setOverlayPlace((int) s[2], s[1] / Math.max(1f, screenH()));
    }

    private void dismiss() {
        prefs.setOverlay(false);
        hide();
        if (onDismiss != null) onDismiss.run();
    }

    private final class Pill extends View {
        private final int slop;
        private float downX, downY, startX, startY;
        private boolean dragging, held;
        private final Handler h = new Handler(Looper.getMainLooper());
        private final Runnable longPress = new Runnable() {
            @Override public void run() {
                held = true;
                dismiss();
            }
        };

        Pill() {
            super(Overlay.this.ctx);
            slop = ViewConfiguration.get(Overlay.this.ctx).getScaledTouchSlop();
            setContentDescription("السرعة");
        }

        @Override protected void onDraw(Canvas canvas) {
            CanvasPainter p = new CanvasPainter(canvas, getWidth(), getHeight());
            OverlayPill.draw(p, getWidth(), getHeight(), d, bps);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = startX = e.getRawX();
                    downY = startY = e.getRawY();
                    dragging = false;
                    held = false;
                    h.postDelayed(longPress, 550);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                    if (!dragging && (Math.abs(dx) > slop || Math.abs(dy) > slop)) {
                        dragging = true;
                        h.removeCallbacks(longPress);
                    }
                    if (dragging) {
                        float[] q = OverlayGeom.drag(startX + dx, startY + dy, lp.width, lp.height,
                                screenW(), screenH(), margin);
                        place(q[0], q[1]);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    h.removeCallbacks(longPress);
                    if (held) return true;
                    if (dragging) drop();
                    else if (e.getActionMasked() == MotionEvent.ACTION_UP) open();
                    return true;
                default:
                    return true;
            }
        }

        private void open() {
            try {
                Intent i = new Intent(Overlay.this.ctx, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                Overlay.this.ctx.startActivity(i);
            } catch (Throwable ignore) { }
        }
    }
}
