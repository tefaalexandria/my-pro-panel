package com.ahmed.deviceboard.draw;

/** The live speed as a neon circle: big number, small unit, ring in the network accent. */
public class SpeedBadge {

    /** draws the badge filling the square (l,t) to (l+size, t+size) */
    public static void draw(Painter p, float l, float t, float size, double bps) {
        float cx = l + size / 2f, cy = t + size / 2f;
        float rad = size * 0.455f;
        p.fillCircle(cx, cy, rad, Theme.CARD);
        p.strokeCircle(cx, cy, rad - size * 0.035f, size * 0.07f, Theme.withAlpha(Theme.NET, 60));
        p.strokeArcGradient(cx, cy, rad - size * 0.035f, -90f, 360f, size * 0.07f, Theme.NET, Theme.NET_HI);

        String v = Fmt.speedNum(bps);
        boolean known = bps >= 0;
        float vs = size * 0.40f;
        float maxW = size * 0.60f;
        float vw = p.textWidth(v, vs, true);
        if (vw > maxW) vs = vs * maxW / vw;
        p.text(v, cx, cy + vs * 0.10f, vs, known ? Theme.TXT : Theme.LABEL, Painter.CENTER, true);
        p.text("Mbps", cx, cy + size * 0.30f, size * 0.115f, Theme.LABEL, Painter.CENTER, false);
    }
}
