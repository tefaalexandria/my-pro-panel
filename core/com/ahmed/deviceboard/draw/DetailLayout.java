package com.ahmed.deviceboard.draw;

/** Draws a Detail screen in the same language as the dashboard cards. */
public class DetailLayout {

    public static class Hit {
        public float[] action;
        public float[][] appButtons = new float[0][];
        public float[][] appRows = new float[0][];
    }

    static final float M = 12;

    static float headH(Detail d) { return 56; }
    static float ringH(Detail d) { return (d.frac >= 0 || !d.big.isEmpty()) ? 150 : 0; }
    static float chartH(Detail d) { return d.chart.length > 3 ? 128 : 0; }

    public static float height(Detail det, float w, float d) {
        float y = M * d + headH(det) * d;
        if (det.frac >= 0) y += ringH(det) * d + 8 * d;
        if (det.chart.length > 3) y += chartH(det) * d + 10 * d;
        y += det.rows.size() * (46 * d + 8 * d);
        if (!det.barsTitle.isEmpty() && det.appRows.isEmpty()) y += 34 * d;
        y += det.bars.size() * (54 * d + 8 * d);
        if (!det.actionLabel.isEmpty()) y += 46 * d + 10 * d;
        if (!det.note.isEmpty()) y += 34 * d;
        if (!det.appRows.isEmpty() && !det.barsTitle.isEmpty()) y += 30 * d;
        y += det.appRows.size() * (58 * d + 8 * d);
        return y + 28 * d;
    }

    public static Hit draw(Painter p, Detail det, float w, float d) {
        Hit hit = new Hit();
        float m = M * d, g = 8 * d;
        float l = m, r = w - m;
        float y = m;

        p.text(det.title, r, y + 26 * d, 21 * d, Theme.TXT, Painter.RIGHT, true);
        y += headH(det) * d;

        if (det.frac >= 0 || !det.big.isEmpty()) {
            float h = ringH(det) * d;
            p.fillRoundRect(l, y, r, y + h, 16 * d, Theme.CARD);
            float rad = Math.min(h * 0.34f, (r - l) * 0.22f);
            float cx = (l + r) / 2f, cy = y + h * 0.5f - (det.sub.isEmpty() ? 0 : 6 * d);
            if (det.frac >= 0) Cards.ring(p, cx, cy, rad, Math.max(3 * d, rad * 0.19f), det.frac, det.accent);
            float vs = Math.min(rad * 0.82f, 40 * d);
            float numW = p.textWidth(det.big, vs, true);
            float us = vs * 0.46f;
            float unitW = det.bigUnit.isEmpty() ? 0 : p.textWidth(det.bigUnit, us, false) + 2 * d;
            float x0 = cx - (numW + unitW) / 2f;
            p.text(det.big, x0, cy + vs * 0.35f, vs, Theme.TXT, Painter.LEFT, true);
            if (unitW > 0) p.text(det.bigUnit, x0 + numW + 2 * d, cy + vs * 0.35f, us, Theme.LABEL, Painter.LEFT, false);
            if (!det.sub.isEmpty()) {
                Cards.textFit(p, det.sub, (l + r) / 2f, y + h - 12 * d, 11 * d, Theme.LABEL, Painter.CENTER, false, r - l - 20 * d);
            }
            y += h + g;
        }

        if (det.chart.length > 3) {
            float h = chartH(det) * d;
            p.fillRoundRect(l, y, r, y + h, 16 * d, Theme.CARD);
            float[] v = det.chart;
            float top = y + 12 * d, bot = y + h - (det.chartNote.isEmpty() ? 12 * d : 26 * d);
            float max = 1;
            for (float f : v) max = Math.max(max, f);
            float stepX = (r - l - 20 * d) / Math.max(1, v.length - 1);
            float[] pts = new float[v.length * 2];
            for (int i = 0; i < v.length; i++) {
                pts[i * 2] = l + 10 * d + stepX * i;
                pts[i * 2 + 1] = bot - (bot - top) * (v[i] / max);
            }
            p.polyline(pts, 2.4f * d, det.accent);
            if (!det.chartNote.isEmpty()) {
                p.text(det.chartNote, r - 10 * d, y + h - 9 * d, 10.5f * d, Theme.LABEL, Painter.RIGHT, false);
            }
            y += h + 10 * d;
        }

        for (Detail.Row row : det.rows) {
            p.fillRoundRect(l, y, r, y + 46 * d, 14 * d, Theme.CARD);
            p.text(row.label, r - 12 * d, y + 28 * d, 13.5f * d, Theme.TXT, Painter.RIGHT, false);
            Cards.textFit(p, row.value, l + 12 * d, y + 28 * d, 13 * d, Theme.TXT, Painter.LEFT, true, (r - l) * 0.5f);
            y += 46 * d + g;
        }

        if (!det.barsTitle.isEmpty() && det.appRows.isEmpty()) {
            p.text(det.barsTitle, r, y + 14 * d, 14 * d, Theme.LABEL, Painter.RIGHT, false);
            y += 34 * d;
        }

        if (!det.actionLabel.isEmpty()) {
            y += 4 * d;
            p.fillRoundRect(l, y, r, y + 46 * d, 14 * d, Theme.withAlpha(Theme.STOR, 40));
            p.strokeRoundRect(l + 0.5f * d, y + 0.5f * d, r - 0.5f * d, y + 46 * d - 0.5f * d, 14 * d,
                    1.1f * d, Theme.withAlpha(Theme.STOR, 140));
            p.text(det.actionLabel, (l + r) / 2f, y + 29 * d, 13.5f * d, Theme.STOR_HI, Painter.CENTER, true);
            hit.action = new float[]{l, y, r, y + 46 * d};
            y += 46 * d + 10 * d;
        }

        if (!det.note.isEmpty()) {
            Cards.textFit(p, det.note, r, y + 16 * d, 11 * d, Theme.DIM, Painter.RIGHT, false, r - l);
            y += 34 * d;
        }

        if (!det.appRows.isEmpty()) {
            if (!det.barsTitle.isEmpty()) {
                p.text(det.barsTitle, r, y + 14 * d, 14 * d, Theme.LABEL, Painter.RIGHT, false);
                y += 30 * d;
            }
            hit.appButtons = new float[det.appRows.size()][];
            hit.appRows = new float[det.appRows.size()][];
            for (int i = 0; i < det.appRows.size(); i++) {
                Detail.AppRow a = det.appRows.get(i);
                float rh = 58 * d;
                p.fillRoundRect(l, y, r, y + rh, 14 * d, Theme.CARD);
                p.strokeRoundRect(l + 0.5f * d, y + 0.5f * d, r - 0.5f * d, y + rh - 0.5f * d, 14 * d,
                        1f * d, Theme.withAlpha(a.color, 60));
                float iconS = 30 * d, iconR = r - 12 * d, iconL = iconR - iconS, iconT = y + 10 * d;
                if (a.icon != null) {
                    p.fillRoundRect(iconL, iconT, iconR, iconT + iconS, 8 * d, Theme.CARD_HI);
                    p.image(a.icon, iconL + 2 * d, iconT + 2 * d, iconR - 2 * d, iconT + iconS - 2 * d);
                }
                Cards.textFit(p, a.name, iconL - 8 * d, y + 24 * d, 13 * d, Theme.TXT, Painter.RIGHT, false, (r - l) * 0.42f);
                if (!a.sub.isEmpty()) {
                    p.text(a.sub, iconL - 8 * d, y + 41 * d, 9.5f * d, Theme.LABEL, Painter.RIGHT, false);
                }
                float cw = 78 * d, ch = 24 * d, cx = l + 10 * d, cy = y + 16 * d;
                p.fillRoundRect(cx, cy, cx + cw, cy + ch, 9 * d, Theme.TRACK);
                p.text("معلومات التطبيق", cx + cw / 2f, cy + ch / 2f + 3.5f * d, 9.5f * d, Theme.TXT, Painter.CENTER, false);
                hit.appButtons[i] = new float[]{cx, cy, cx + cw, cy + ch};
                hit.appRows[i] = new float[]{l, y, r, y + rh};
                y += rh + 8 * d;
            }
        }

        for (Detail.Bar bar : det.bars) {
            p.fillRoundRect(l, y, r, y + 54 * d, 14 * d, Theme.CARD);
            Cards.textFit(p, bar.label, r - 12 * d, y + 22 * d, 12.5f * d, Theme.TXT, Painter.RIGHT, false, (r - l) * 0.55f);
            p.text(bar.value, l + 12 * d, y + 22 * d, 12 * d, Theme.LABEL, Painter.LEFT, false);
            float bl = r - 12 * d - (r - l - 24 * d) * 1.0f, bw = (r - l - 24 * d);
            p.fillRoundRect(r - 12 * d - bw, y + 34 * d, r - 12 * d, y + 42 * d, 4 * d, Theme.TRACK);
            float f = Math.max(0, Math.min(1, bar.frac));
            if (f > 0.01f) {
                p.fillRoundRect(r - 12 * d - bw * f, y + 34 * d, r - 12 * d, y + 42 * d, 4 * d, Theme.GREEN);
            }
            y += 54 * d + g;
        }
        return hit;
    }
}
