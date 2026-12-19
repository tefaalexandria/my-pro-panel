package com.ahmed.deviceboard.preview;

import com.ahmed.deviceboard.draw.Painter;

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/** Java2D implementation of Painter, used only to render previews off-device. */
public class J2DPainter implements Painter {
    private final Graphics2D g;
    private final float w, h;
    private final Map<String, Font> fonts = new HashMap<>();
    private static Font baseRegular, baseBold;

    static {
        try {
            baseRegular = Font.createFont(Font.TRUETYPE_FONT,
                    new File("/usr/share/fonts/truetype/noto/NotoSansArabic-Regular.ttf"));
            baseBold = Font.createFont(Font.TRUETYPE_FONT,
                    new File("/usr/share/fonts/truetype/noto/NotoSansArabic-Bold.ttf"));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public J2DPainter(Graphics2D g, float w, float h) {
        this.g = g;
        this.w = w;
        this.h = h;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    private static boolean hasArabic(String s) {
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x0600 && ch <= 0x06FF) return true;
        }
        return false;
    }

    private Font font(String text, float size, boolean bold) {
        String k = size + (bold ? "b" : "r");
        Font f = fonts.get(k);
        if (f == null) {
            f = new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, 12).deriveFont(size);
            fonts.put(k, f);
        }
        return f;
    }

    private static Color c(int argb) { return new Color(argb, true); }

    @Override public float w() { return w; }
    @Override public float h() { return h; }
    @Override public void save() { }
    @Override public void restore() { }
    @Override public void clipRect(float l, float t, float r, float b) { }
    @Override public void translate(float dx, float dy) { g.translate(dx, dy); }

    @Override public void fillRect(float l, float t, float r, float b, int color) {
        g.setColor(c(color));
        g.fill(new Rectangle2D.Float(l, t, r - l, b - t));
    }

    @Override public void fillRoundRect(float l, float t, float r, float b, float rad, int color) {
        g.setColor(c(color));
        g.fill(new RoundRectangle2D.Float(l, t, r - l, b - t, rad * 2, rad * 2));
    }

    @Override public void strokeRoundRect(float l, float t, float r, float b, float rad, float sw, int color) {
        g.setColor(c(color));
        g.setStroke(new BasicStroke(sw));
        g.draw(new RoundRectangle2D.Float(l, t, r - l, b - t, rad * 2, rad * 2));
    }

    @Override public void fillCircle(float cx, float cy, float rad, int color) {
        g.setColor(c(color));
        g.fill(new Ellipse2D.Float(cx - rad, cy - rad, rad * 2, rad * 2));
    }

    @Override public void strokeCircle(float cx, float cy, float rad, float sw, int color) {
        g.setColor(c(color));
        g.setStroke(new BasicStroke(sw));
        g.draw(new Ellipse2D.Float(cx - rad, cy - rad, rad * 2, rad * 2));
    }

    @Override public void strokeArc(float cx, float cy, float rad, float start, float sweep, float sw, int color) {
        g.setColor(c(color));
        g.setStroke(new BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Float(cx - rad, cy - rad, rad * 2, rad * 2, start, -sweep, Arc2D.OPEN));
    }

    @Override public void strokeArcGradient(float cx, float cy, float rad, float start, float sweep,
                                           float sw, int from, int to) {
        g.setPaint(new java.awt.LinearGradientPaint(cx - rad, cy - rad, cx + rad, cy + rad,
                new float[]{0f, 1f}, new Color[]{c(from), c(to)}));
        g.setStroke(new BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Float(cx - rad, cy - rad, rad * 2, rad * 2, start, -sweep, Arc2D.OPEN));
    }

    @Override public void fillPie(float cx, float cy, float rad, float start, float sweep, int color) {
        g.setColor(c(color));
        g.fill(new Arc2D.Float(cx - rad, cy - rad, rad * 2, rad * 2, start, -sweep, Arc2D.PIE));
    }

    @Override public void line(float x1, float y1, float x2, float y2, float sw, int color) {
        g.setColor(c(color));
        g.setStroke(new BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(x1, y1, x2, y2));
    }

    private Path2D path(float[] pts) {
        Path2D.Float p = new Path2D.Float();
        p.moveTo(pts[0], pts[1]);
        for (int i = 2; i + 1 < pts.length; i += 2) p.lineTo(pts[i], pts[i + 1]);
        return p;
    }

    @Override public void polyline(float[] pts, float sw, int color) {
        g.setColor(c(color));
        g.setStroke(new BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path(pts));
    }

    @Override public void fillPolygon(float[] pts, int color) {
        g.setColor(c(color));
        g.fill(path(pts));
    }

    @Override public void fillPolygonGradient(float[] pts, int top, int bottom) {
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (int i = 1; i < pts.length; i += 2) { min = Math.min(min, pts[i]); max = Math.max(max, pts[i]); }
        g.setPaint(new GradientPaint(0, min, c(top), 0, max, c(bottom)));
        g.fill(path(pts));
    }

    @Override public void text(String s, float x, float y, float size, int color, int align, boolean bold) {
        if (s == null || s.isEmpty()) return;
        Font f = font(s, size, bold);
        FontRenderContext frc = g.getFontRenderContext();
        TextLayout tl = new TextLayout(s, f, frc);
        float adv = tl.getAdvance();
        float dx = align == CENTER ? -adv / 2f : (align == RIGHT ? -adv : 0);
        g.setColor(c(color));
        tl.draw(g, x + dx, y);
    }

    @Override public float textWidth(String s, float size, boolean bold) {
        if (s == null || s.isEmpty()) return 0;
        return new TextLayout(s, font(s, size, bold), g.getFontRenderContext()).getAdvance();
    }

    @Override public void image(Object img, float l, float t, float r, float b) {
        if (!(img instanceof java.awt.Image)) return;
        g.drawImage((java.awt.Image) img, Math.round(l), Math.round(t),
                Math.round(r - l), Math.round(b - t), null);
    }

    @Override public float ascent(float size, boolean bold) {
        return font("0", size, bold).getLineMetrics("0", g.getFontRenderContext()).getAscent();
    }
}
