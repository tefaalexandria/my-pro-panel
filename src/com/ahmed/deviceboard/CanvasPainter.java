package com.ahmed.deviceboard;

import android.graphics.*;

import com.ahmed.deviceboard.draw.Painter;

public class CanvasPainter implements Painter {
    private final Canvas c;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float w, h;
    private final RectF rect = new RectF();
    private final Path path = new Path();

    public CanvasPainter(Canvas c, float w, float h) {
        this.c = c;
        this.w = w;
        this.h = h;
        fill.setStyle(Paint.Style.FILL);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        txt.setStyle(Paint.Style.FILL);
        txt.setTypeface(Typeface.DEFAULT);
        txt.setSubpixelText(true);
    }

    @Override public float w() { return w; }
    @Override public float h() { return h; }
    @Override public void save() { c.save(); }
    @Override public void restore() { c.restore(); }
    @Override public void clipRect(float l, float t, float r, float b) { c.clipRect(l, t, r, b); }
    @Override public void translate(float dx, float dy) { c.translate(dx, dy); }

    @Override public void fillRect(float l, float t, float r, float b, int color) {
        fill.setColor(color);
        c.drawRect(l, t, r, b, fill);
    }

    @Override public void fillRoundRect(float l, float t, float r, float b, float rad, int color) {
        fill.setColor(color);
        rect.set(l, t, r, b);
        c.drawRoundRect(rect, rad, rad, fill);
    }

    @Override public void strokeRoundRect(float l, float t, float r, float b, float rad, float sw, int color) {
        stroke.setColor(color);
        stroke.setStrokeWidth(sw);
        rect.set(l, t, r, b);
        c.drawRoundRect(rect, rad, rad, stroke);
    }

    @Override public void fillCircle(float cx, float cy, float rad, int color) {
        fill.setColor(color);
        c.drawCircle(cx, cy, rad, fill);
    }

    @Override public void strokeCircle(float cx, float cy, float rad, float sw, int color) {
        stroke.setColor(color);
        stroke.setStrokeWidth(sw);
        c.drawCircle(cx, cy, rad, stroke);
    }

    @Override public void strokeArc(float cx, float cy, float rad, float start, float sweep, float sw, int color) {
        stroke.setColor(color);
        stroke.setStrokeWidth(sw);
        rect.set(cx - rad, cy - rad, cx + rad, cy + rad);
        c.drawArc(rect, start, sweep, false, stroke);
    }

    @Override public void strokeArcGradient(float cx, float cy, float rad, float start, float sweep, float sw, int from, int to) {
        float span = Math.min(1f, Math.abs(sweep) / 360f);
        android.graphics.SweepGradient sg = new android.graphics.SweepGradient(cx, cy,
                new int[]{from, to}, new float[]{0f, Math.max(0.01f, span)});
        android.graphics.Matrix m = new android.graphics.Matrix();
        m.setRotate(start, cx, cy);
        sg.setLocalMatrix(m);
        stroke.setShader(sg);
        stroke.setStrokeWidth(sw);
        rect.set(cx - rad, cy - rad, cx + rad, cy + rad);
        c.drawArc(rect, start, sweep, false, stroke);
        stroke.setShader(null);
    }

    @Override public void image(Object img, float l, float t, float r, float b) {
        if (!(img instanceof Bitmap)) return;
        rect.set(l, t, r, b);
        fill.setShader(null);
        fill.setColor(0xFFFFFFFF);
        c.drawBitmap((Bitmap) img, null, rect, fill);
    }

    @Override public void fillPie(float cx, float cy, float rad, float start, float sweep, int color) {
        fill.setColor(color);
        rect.set(cx - rad, cy - rad, cx + rad, cy + rad);
        c.drawArc(rect, start, sweep, true, fill);
    }

    @Override public void line(float x1, float y1, float x2, float y2, float sw, int color) {
        stroke.setColor(color);
        stroke.setStrokeWidth(sw);
        c.drawLine(x1, y1, x2, y2, stroke);
    }

    @Override public void polyline(float[] pts, float sw, int color) {
        stroke.setColor(color);
        stroke.setStrokeWidth(sw);
        path.reset();
        path.moveTo(pts[0], pts[1]);
        for (int i = 2; i + 1 < pts.length; i += 2) path.lineTo(pts[i], pts[i + 1]);
        c.drawPath(path, stroke);
    }

    @Override public void fillPolygon(float[] pts, int color) {
        fill.setColor(color);
        path.reset();
        path.moveTo(pts[0], pts[1]);
        for (int i = 2; i + 1 < pts.length; i += 2) path.lineTo(pts[i], pts[i + 1]);
        path.close();
        c.drawPath(path, fill);
    }

    @Override public void fillPolygonGradient(float[] pts, int top, int bottom) {
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (int i = 1; i < pts.length; i += 2) {
            min = Math.min(min, pts[i]);
            max = Math.max(max, pts[i]);
        }
        if (max - min < 1f) max = min + 1f;
        fill.setShader(new LinearGradient(0, min, 0, max, top, bottom, Shader.TileMode.CLAMP));
        path.reset();
        path.moveTo(pts[0], pts[1]);
        for (int i = 2; i + 1 < pts.length; i += 2) path.lineTo(pts[i], pts[i + 1]);
        path.close();
        c.drawPath(path, fill);
        fill.setShader(null);
    }

    @Override public void text(String s, float x, float y, float size, int color, int align, boolean bold) {
        if (s == null || s.isEmpty()) return;
        txt.setTextSize(size);
        txt.setColor(color);
        txt.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        txt.setTextAlign(align == CENTER ? Paint.Align.CENTER : (align == RIGHT ? Paint.Align.RIGHT : Paint.Align.LEFT));
        c.drawText(s, x, y, txt);
    }

    @Override public float textWidth(String s, float size, boolean bold) {
        if (s == null || s.isEmpty()) return 0;
        txt.setTextSize(size);
        txt.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        return txt.measureText(s);
    }

    @Override public float ascent(float size, boolean bold) {
        txt.setTextSize(size);
        txt.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        return -txt.ascent();
    }
}
