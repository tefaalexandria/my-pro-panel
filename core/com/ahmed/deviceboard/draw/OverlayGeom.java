package com.ahmed.deviceboard.draw;

/** Where the floating pill sits: clamped to the screen while dragged, snapped to an edge when dropped. */
public class OverlayGeom {

    public static final int LEFT = 0, RIGHT = 1;

    public static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /** free position during the drag: the pill never leaves the screen */
    public static float[] drag(float x, float y, float w, float h, float screenW, float screenH, float margin) {
        return new float[]{
                clamp(x, margin, Math.max(margin, screenW - w - margin)),
                clamp(y, margin, Math.max(margin, screenH - h - margin))};
    }

    /** the resting place: nearest horizontal edge, same height. {x, y, edge} */
    public static float[] snap(float x, float y, float w, float h, float screenW, float screenH, float margin) {
        int edge = (x + w / 2f) < screenW / 2f ? LEFT : RIGHT;
        float nx = edge == LEFT ? margin : screenW - w - margin;
        float ny = clamp(y, margin, Math.max(margin, screenH - h - margin));
        return new float[]{nx, ny, edge};
    }
}
