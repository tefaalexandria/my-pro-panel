package com.ahmed.deviceboard.draw;

/** Minimal 2D painter. Implemented by Android Canvas and by Java2D for previews. */
public interface Painter {
    int LEFT = 0, CENTER = 1, RIGHT = 2;

    float w();
    float h();

    void save();
    void restore();
    void clipRect(float l, float t, float r, float b);

    void translate(float dx, float dy);

    void fillRect(float l, float t, float r, float b, int color);
    void fillRoundRect(float l, float t, float r, float b, float rad, int color);
    void strokeRoundRect(float l, float t, float r, float b, float rad, float sw, int color);
    void fillCircle(float cx, float cy, float rad, int color);
    void strokeCircle(float cx, float cy, float rad, float sw, int color);
    /** angles in degrees, 0 = 3 o'clock, positive clockwise (Android convention) */
    void strokeArc(float cx, float cy, float rad, float start, float sweep, float sw, int color);
    void fillPie(float cx, float cy, float rad, float start, float sweep, int color);
    void line(float x1, float y1, float x2, float y2, float sw, int color);
    void polyline(float[] pts, float sw, int color);
    void fillPolygon(float[] pts, int color);
    /** gradient fill of a polygon from top color to bottom color */
    void fillPolygonGradient(float[] pts, int top, int bottom);

    /** an arc whose colour runs from one end to the other */
    void strokeArcGradient(float cx, float cy, float rad, float start, float sweep, float sw, int from, int to);

    /** draws an icon (a Bitmap on Android) into the box */
    void image(Object img, float l, float t, float r, float b);

    void text(String s, float x, float y, float size, int color, int align, boolean bold);
    float textWidth(String s, float size, boolean bold);
    /** distance from the baseline up to the top of a digit, positive */
    float ascent(float size, boolean bold);
}
