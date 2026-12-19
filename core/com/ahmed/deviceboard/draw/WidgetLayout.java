package com.ahmed.deviceboard.draw;

/** Home-screen widget: seven gauges, laid out right to left. */
public class WidgetLayout {

    static float[] widths(float total, float gap, float... wt) {
        float sum = 0;
        for (float v : wt) sum += v;
        float avail = total - gap * (wt.length - 1);
        float[] out = new float[wt.length];
        for (int i = 0; i < wt.length; i++) out[i] = avail * wt[i] / sum;
        return out;
    }

    public static float dayFrac(Snap s) {
        try {
            String[] p = s.time.split(":");
            int h = Integer.parseInt(p[0].trim()), m = Integer.parseInt(p[1].trim());
            return Fmt.clamp((h * 60 + m) / 1440f, 0, 1);
        } catch (Exception e) {
            return 0;
        }
    }

    /** the seven card rects, in the order weather, net, stor, clock, batt, steps, cpu */
    public static float[][] cells(float w, float h, float d) {
        float m = 10 * d, g = 8 * d;
        float l = m, t = m, r = w - m, b = h - m;
        float topH = (b - t - g) * 0.46f;
        float botT = t + topH + g, botH = b - botT;
        float[][] out = new float[7][];
        float[] w1 = widths(r - l, g, 0.30f, 0.40f, 0.30f);
        float x = r;
        float a = x - w1[0]; out[0] = new float[]{a, t, x, t + topH}; x = a - g;
        float c = x - w1[1]; out[1] = new float[]{c, t, x, t + topH}; x = c - g;
        float e = x - w1[2]; out[2] = new float[]{e, t, x, t + topH};
        float[] w2 = widths(r - l, g, 0.30f, 0.18f, 0.22f, 0.30f);
        x = r;
        float q = x - w2[0]; out[3] = new float[]{q, botT, x, botT + botH}; x = q - g;
        float f = x - w2[1]; out[4] = new float[]{f, botT, x, botT + botH}; x = f - g;
        float hh = x - w2[2]; out[5] = new float[]{hh, botT, x, botT + botH}; x = hh - g;
        float k = x - w2[3]; out[6] = new float[]{k, botT, x, botT + botH};
        return out;
    }

    public static final String[] KEYS = {"weather", "net", "stor", "clock", "batt", "steps", "cpu"};

    /**
     * One tile, drawn at the origin of its own bitmap and sized from the cell it was actually given:
     * the label gets its own line at the top, the value gets everything below it, and neither can
     * grow into the other.
     */
    public static void drawCell(Painter p, Snap s, int idx, float w, float h, float d) {
        String label;
        String value = "--";
        String unit = "";
        String sub = "";
        float frac = -1;
        int accent;
        switch (idx) {
            case 0:
                label = "الطقس";
                accent = Theme.ORANGE;
                boolean ok = !Float.isNaN(s.tempC) && s.tempC > -90f;
                value = ok ? String.valueOf(Math.round(s.tempC)) : "--";
                unit = ok ? "°" : "";
                sub = ok ? s.cond : "";
                frac = ok ? Fmt.clamp((s.tempC - 5f) / 40f, 0.02f, 1f) : -1;
                break;
            case 1:
                label = "الشبكة";
                accent = Theme.NET;
                value = Fmt.speedNum(s.downBps);
                unit = "Mbps";
                sub = s.todayBytes < 0 ? "" : Fmt.bytes(s.todayBytes);
                break;
            case 2:
                label = "التخزين";
                accent = Theme.STOR;
                value = s.storTotal > 0 ? String.valueOf(Math.round((float) s.storUsed / s.storTotal * 100)) : "--";
                unit = s.storTotal > 0 ? "%" : "";
                frac = s.storTotal > 0 ? (float) s.storUsed / s.storTotal : -1;
                break;
            case 3:
                if (s.stale) {
                    // an old reading is never dressed up as the current time
                    label = "آخر تحديث";
                    accent = Theme.ORANGE;
                    value = s.stampTime.isEmpty() ? "--" : s.stampTime;
                    sub = s.date;
                    frac = -1;
                } else {
                    label = "";
                    accent = Theme.BLUE;
                    value = s.time;
                    sub = s.date;
                    frac = dayFrac(s);
                }
                break;
            case 4:
                label = "البطارية";
                accent = s.batt >= 0 && s.batt <= 15 ? Theme.RED : Theme.BATT;
                value = s.batt < 0 ? "--" : String.valueOf(s.batt);
                unit = s.batt < 0 ? "" : "%";
                frac = s.batt < 0 ? -1 : s.batt / 100f;
                break;
            case 5:
                label = "الخطوات";
                accent = Theme.STEPS;
                value = s.steps < 0 ? "--" : String.valueOf(s.steps);
                frac = s.steps < 0 ? -1 : Fmt.clamp((float) s.steps / s.stepGoal, 0, 1);
                break;
            default:
                label = "المعالج";
                accent = Theme.CPU;
                boolean hasLoad = s.cpu >= 0;
                boolean hasFreq = !hasLoad && s.cpuFreqMhz > 0;
                value = hasLoad ? String.valueOf(Math.round(s.cpu))
                        : (hasFreq ? String.format(java.util.Locale.US, "%.1f", s.cpuFreqMhz / 1000.0) : "--");
                unit = hasLoad ? "%" : (hasFreq ? "GHz" : "");
                frac = hasFreq && s.cpuMaxMhz > 0 ? Fmt.clamp((float) s.cpuFreqMhz / s.cpuMaxMhz, 0.02f, 1f) : -1;
                break;
        }

        p.fillRoundRect(0, 0, w, h, 13 * d, Theme.CARD);
        // an old reading is marked on every tile, not only on the clock
        int edge = s.stale ? Theme.ORANGE : accent;
        p.strokeRoundRect(0.5f * d, 0.5f * d, w - 0.5f * d, h - 0.5f * d, 13 * d,
                (s.stale ? 1.6f : 1f) * d, Theme.withAlpha(edge, s.stale ? 170 : 70));

        float padX = Math.max(4 * d, Math.min(w * 0.07f, 10 * d));
        float padY = Math.max(3 * d, Math.min(h * 0.07f, 8 * d));
        float innerW = Math.max(8 * d, w - 2 * padX);

        // the label owns the top band and nothing else may enter it
        float labelBand = label.isEmpty() ? 0 : Math.max(6 * d, Math.min(h * 0.24f, 12 * d));
        float labelSize = labelBand * 0.88f;
        float boltSpace = (idx == 4 && s.charging) ? labelBand * 0.62f + 4 * d : 0;
        if (!label.isEmpty()) {
            Cards.textFit(p, label, w - padX, padY + labelSize * 0.86f, labelSize, Theme.LABEL,
                    Painter.RIGHT, false, innerW - boltSpace);
        }
        if (boltSpace > 0) chargeBolt(p, padX, padY, labelBand, d);

        boolean hasBar = frac >= 0 && h > 44 * d;
        float barH = Math.max(2 * d, Math.min(h * 0.05f, 4 * d));
        float subSize = Math.min(h * 0.13f, 8.5f * d);
        // the small line only comes in when it leaves the value a real number to sit in
        boolean hasSub = !sub.isEmpty() && (h - labelBand - 2 * padY) > 18 * d + subSize * 1.4f;
        float subH = hasSub ? subSize * 1.5f : 0;
        float vTop = padY + labelBand + (labelBand > 0 ? 1.5f * d : 0);
        float vBot = h - padY - (hasBar ? barH + 3 * d : 0) - subH;
        float availH = Math.max(5 * d, vBot - vTop);
        float valueSize = Math.min(Math.min(availH * 0.9f, w * 0.46f), 34 * d);

        float numW = p.textWidth(value, valueSize, true);
        float unitSize = valueSize * 0.42f;
        float unitW = unit.isEmpty() ? 0 : p.textWidth(unit, unitSize, false) + 1.5f * d;
        float total = numW + unitW;
        if (total > innerW && total > 0) {
            float k = innerW / total;
            valueSize *= k;
            unitSize *= k;
            numW *= k;
            unitW *= k;
            total *= k;
        }
        float cx = w / 2f;
        float baseline = vTop + availH * 0.5f + valueSize * 0.34f;
        float x0 = cx - total / 2f;
        p.text(value, x0, baseline, valueSize, Theme.TXT, Painter.LEFT, true);
        if (unitW > 0) p.text(unit, x0 + numW + 1.5f * d, baseline, unitSize, Theme.LABEL, Painter.LEFT, false);

        if (hasSub) {
            Cards.textFit(p, sub, cx, baseline + subSize * 1.35f, subSize, Theme.LABEL, Painter.CENTER, false, innerW);
        }
        if (hasBar) {
            float bt = h - padY - barH;
            p.fillRoundRect(padX, bt, w - padX, bt + barH, barH / 2f, Theme.TRACK);
            if (frac > 0.01f) {
                float end = padX + Math.max(barH, (w - 2 * padX) * Math.min(1f, frac));
                p.fillRoundRect(padX, bt, end, bt + barH, barH / 2f, accent);
            }
        }
    }

    /** the charging mark, kept inside the label band so it can never touch the value */
    static void chargeBolt(Painter p, float x, float y, float band, float d) {
        float bh = Math.max(6 * d, band * 0.72f), bw = bh * 0.56f;
        float bx = x, by = y + band * 0.12f;
        float[] bolt = {
                bx + bw * 0.62f, by,
                bx + bw * 0.02f, by + bh * 0.56f,
                bx + bw * 0.44f, by + bh * 0.56f,
                bx + bw * 0.34f, by + bh,
                bx + bw * 0.98f, by + bh * 0.42f,
                bx + bw * 0.52f, by + bh * 0.42f
        };
        p.fillPolygon(bolt, Theme.BATT_HI);
    }

    /** the whole widget, built from the same tiles the launcher gets, so a render cannot drift from it */
    public static void draw(Painter p, Snap s, float w, float h, float d) {
        p.fillRoundRect(0, 0, w, h, 24 * d, Theme.BG);
        float[][] cs = cells(w, h, d);
        for (int i = 0; i < cs.length; i++) {
            float[] r = cs[i];
            p.save();
            p.clipRect(r[0], r[1], r[2], r[3]);
            p.translate(r[0], r[1]);
            drawCell(p, s, i, r[2] - r[0], r[3] - r[1], d);
            p.restore();
        }
    }
}
