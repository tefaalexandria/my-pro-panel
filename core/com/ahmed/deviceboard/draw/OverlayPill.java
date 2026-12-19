package com.ahmed.deviceboard.draw;

/** The floating speed pill drawn over other apps: dark, small, the number big and the unit under it. */
public class OverlayPill {

    public static final float W_DP = 96, H_DP = 42;

    public static void draw(Painter p, float w, float h, float d, double bps) {
        float rad = h / 2f;
        p.fillRoundRect(0, 0, w, h, rad, 0xF212121A);
        p.strokeRoundRect(0.8f * d, 0.8f * d, w - 0.8f * d, h - 0.8f * d, rad,
                Math.max(1f, 1.1f * d), Theme.withAlpha(Theme.NET, 130));

        float barT = h * 0.26f, barB = h * 0.74f;
        p.fillRoundRect(7 * d, barT, 9.4f * d, barB, 1.4f * d, Theme.NET);

        float cx = w / 2f + 3 * d;
        String v = Fmt.speedNum(bps);
        boolean known = bps >= 0;
        float vs = h * 0.44f;
        float maxW = w * 0.52f;
        float vw = p.textWidth(v, vs, true);
        if (vw > maxW) vs = vs * maxW / vw;
        p.text(v, cx, h * 0.52f, vs, known ? Theme.TXT : Theme.LABEL, Painter.CENTER, true);
        p.text("Mbps", cx, h * 0.84f, h * 0.20f, Theme.LABEL, Painter.CENTER, false);
    }
}
