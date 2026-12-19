package com.ahmed.deviceboard.draw;

import java.util.Locale;

/** Card painters shared by the home-screen widget and the app screen. One neon accent per card. */
public class Cards {

    static final float START = 135f;
    static final float SWEEP = 270f;

    public static void card(Painter p, float l, float t, float r, float b, float d) {
        card(p, l, t, r, b, d, Theme.EDGE);
    }

    /** a card with a faint edge in its own accent */
    public static void card(Painter p, float l, float t, float r, float b, float d, int accent) {
        p.fillRoundRect(l, t, r, b, 18 * d, Theme.CARD);
        p.strokeRoundRect(l + 0.5f * d, t + 0.5f * d, r - 0.5f * d, b - 0.5f * d, 18 * d, 1.1f * d,
                Theme.withAlpha(accent, 70));
    }

    static float fit(Painter p, String s, float size, boolean bold, float maxW) {
        if (s == null || s.isEmpty()) return size;
        float w = p.textWidth(s, size, bold);
        if (w <= maxW || w <= 0) return size;
        return Math.max(size * maxW / w, size * 0.45f);
    }

    static void textFit(Painter p, String s, float x, float y, float size, int color, int align, boolean bold, float maxW) {
        p.text(s, x, y, fit(p, s, size, bold, maxW), color, align, bold);
    }

    static void title(Painter p, String s, float l, float t, float r, float d, float size) {
        p.text(s, r - 12 * d, t + size * 1.3f, size, Theme.LABEL, Painter.RIGHT, false);
    }

    public static void ring(Painter p, float cx, float cy, float rad, float sw, float frac, int color) {
        ring(p, cx, cy, rad, sw, frac, color, Theme.withAlpha(color, 255));
    }

    /** thick arc with a soft glow and a colour that runs along it */
    public static void ring(Painter p, float cx, float cy, float rad, float sw, float frac, int from, int to) {
        p.strokeArc(cx, cy, rad, START, SWEEP, sw, Theme.TRACK);
        if (frac <= 0.004f) return;
        float sweep = SWEEP * Math.min(1f, frac);
        p.strokeArc(cx, cy, rad, START, sweep, sw * 2.8f, Theme.withAlpha(from, 24));
        p.strokeArc(cx, cy, rad, START, sweep, sw * 1.8f, Theme.withAlpha(from, 44));
        p.strokeArcGradient(cx, cy, rad, START, sweep, sw, from, to);
    }

    static void ringCard(Painter p, float l, float t, float r, float b, float d,
                         String title, String value, String unit, String sub, String sub2,
                         float frac, int from, int to) {
        card(p, l, t, r, b, d, from);
        float w = r - l, h = b - t, hDp = h / d;
        float ts = Math.min(10.5f * d, h * 0.16f);
        boolean withSub = sub != null && sub.length() > 0 && hDp >= 76;
        boolean withSub2 = sub2 != null && sub2.length() > 0 && hDp >= 96;
        float subS = Math.min(9.2f * d, h * 0.135f);
        title(p, title, l, t, r, d, ts);
        float titleBand = ts * 1.9f;
        float subBand = (withSub ? subS * 1.9f : 4 * d) + (withSub2 ? subS * 1.45f : 0);
        float ringArea = h - titleBand - subBand;
        float rad = Math.min(ringArea * 0.44f, w * 0.30f);
        float cx = (l + r) / 2f, cy = t + titleBand + ringArea * 0.5f;
        ring(p, cx, cy, rad, Math.max(2.6f, rad * 0.17f), frac, from, to);
        float vs = Math.min(rad * 0.82f, w * 0.34f);
        float us = vs * 0.46f;
        float numW = p.textWidth(value, vs, true);
        float unitW = (unit == null || unit.isEmpty()) ? 0 : p.textWidth(unit, us, false) + 1.5f * d;
        float total = numW + unitW;
        float cap = rad * 1.55f;
        if (total > cap && total > 0) {
            float k = cap / total;
            vs *= k; us *= k; numW *= k; unitW *= k; total *= k;
        }
        float x0 = cx - total / 2f;
        p.text(value, x0, cy + vs * 0.35f, vs, Theme.TXT, Painter.LEFT, true);
        if (unitW > 0) p.text(unit, x0 + numW + 1.5f * d, cy + vs * 0.35f, us, Theme.LABEL, Painter.LEFT, false);
        if (withSub) {
            textFit(p, sub, (l + r) / 2f, b - (withSub2 ? subS * 1.55f : subS * 0.55f), subS,
                    Theme.LABEL, Painter.CENTER, false, w - 14 * d);
        }
        if (withSub2) {
            textFit(p, sub2, (l + r) / 2f, b - subS * 0.5f, subS * 0.9f,
                    Theme.DIM, Painter.CENTER, false, w - 14 * d);
        }
    }

    static void bar(Painter p, float l, float t, float r, float h, float rad, float frac, int color) {
        p.fillRoundRect(l, t, r, t + h, rad, Theme.TRACK);
        if (frac > 0.002f) {
            float end = l + Math.max(h, (r - l) * Math.min(1f, frac));
            p.fillRoundRect(l, t, end, t + h, rad, color);
        }
    }

    /** the live speed with the last minute behind it */
    static void netCard(Painter p, float l, float t, float r, float b, float d, Snap s) {
        card(p, l, t, r, b, d, Theme.NET);
        float w = r - l, h = b - t;
        float ts = Math.min(10.5f * d, h * 0.16f);
        title(p, "الشبكة", l, t, r, d, ts);
        float subS = Math.min(9.2f * d, h * 0.13f);
        float titleBand = ts * 1.9f;
        float bottomBand = subS * 1.9f;
        float areaTop = t + titleBand + 2 * d;
        float areaBot = b - bottomBand;

        float[] sp = s.netSpark;
        if (sp.length >= 2) {
            float stepX = (r - l - 24 * d) / (sp.length - 1);
            float[] pts = new float[sp.length * 2];
            for (int i = 0; i < sp.length; i++) {
                pts[i * 2] = l + 12 * d + stepX * i;
                pts[i * 2 + 1] = areaBot - (areaBot - areaTop) * Fmt.clamp(sp[i], 0, 1);
            }
            float[] fillPts = new float[pts.length + 4];
            System.arraycopy(pts, 0, fillPts, 0, pts.length);
            fillPts[pts.length] = l + 12 * d + stepX * (sp.length - 1);
            fillPts[pts.length + 1] = areaBot;
            fillPts[pts.length + 2] = l + 12 * d;
            fillPts[pts.length + 3] = areaBot;
            p.fillPolygonGradient(fillPts, Theme.withAlpha(Theme.NET, 90), Theme.withAlpha(Theme.NET_HI, 6));
            p.polyline(pts, Math.max(1.4f, 1.5f * d), Theme.withAlpha(Theme.NET_HI, 210));
        }

        float cy = (areaTop + areaBot) / 2f;
        String v = Fmt.speedNum(s.downBps);
        float vs = Math.min((areaBot - areaTop) * 0.52f, w * 0.22f);
        float vw = p.textWidth(v, vs, true);
        if (vw > w * 0.46f) vs = vs * (w * 0.46f) / vw;
        p.text(v, (l + r) / 2f, cy + vs * 0.22f, vs, Theme.TXT, Painter.CENTER, true);
        p.text("Mbps", (l + r) / 2f, cy + vs * 0.92f, vs * 0.34f, Theme.LABEL, Painter.CENTER, false);

        float base = b - subS * 0.55f;
        String today = s.todayBytes < 0 ? "--" : Fmt.bytes(s.todayBytes);
        p.text(today, l + 12 * d, base, subS, Theme.LABEL, Painter.LEFT, false);
        String up = "↑ " + Fmt.speedNum(s.upBps);
        p.text(up, r - 12 * d, base, subS, Theme.LABEL, Painter.RIGHT, false);
    }

    static void weatherCard(Painter p, float l, float t, float r, float b, float d, Snap s) {
        card(p, l, t, r, b, d, Theme.ORANGE);
        float w = r - l, h = b - t, hDp = h / d;
        float ts = Math.min(10.5f * d, h * 0.16f);
        title(p, "الطقس", l, t, r, d, ts);
        boolean ok = !Float.isNaN(s.tempC) && s.tempC > -90f;
        boolean roomy = hDp >= 92;
        float titleBand = ts * 1.9f;
        float barH = Math.max(3 * d, h * 0.045f);
        float contentTop = t + titleBand;
        float contentBot = b - 8 * d - barH - 2 * d;
        float contentH = contentBot - contentTop;
        float big = Math.min(contentH * (roomy ? 0.52f : 0.50f), w * 0.34f);
        float base = contentTop + big * 0.95f;
        String temp = ok ? String.valueOf(Math.round(s.tempC)) : "--";
        p.text(temp, l + 12 * d, base, big, Theme.TXT, Painter.LEFT, true);
        float tw = p.textWidth(temp, big, true);
        p.text("°", l + 12 * d + tw + 0.5f * d, base - big * 0.42f, big * 0.46f, Theme.TXT, Painter.LEFT, true);

        float ir = Math.min(big * 0.30f, w * 0.13f);
        float icx = r - 12 * d - ir, icy = contentTop + big * 0.42f;
        if (s.night) {
            p.fillCircle(icx, icy, ir, Theme.ORANGE);
            p.fillCircle(icx + ir * 0.62f, icy - ir * 0.48f, ir * 0.95f, Theme.CARD);
        } else {
            p.fillCircle(icx, icy, ir * 0.66f, Theme.ORANGE);
            for (int i = 0; i < 8; i++) {
                double ang = Math.toRadians(i * 45);
                p.line(icx + (float) Math.cos(ang) * ir * 0.92f, icy + (float) Math.sin(ang) * ir * 0.92f,
                       icx + (float) Math.cos(ang) * ir * 1.32f, icy + (float) Math.sin(ang) * ir * 1.32f,
                       Math.max(1.1f, ir * 0.15f), Theme.ORANGE);
            }
        }
        float ls = Math.min(10.5f * d, h * 0.155f);
        float barTop = b - 8 * d - barH;
        float condY = Math.min(base + ls * 1.30f, barTop - 4f * d);
        textFit(p, ok ? s.cond : "بدون بيانات", l + 12 * d, condY, ls, Theme.TXT, Painter.LEFT, false, w - 24 * d);
        if (roomy) {
            textFit(p, s.place, l + 12 * d, condY + ls * 1.45f, ls * 0.90f, Theme.LABEL, Painter.LEFT, false, w - 24 * d);
        }
        float fr = ok ? Fmt.clamp((s.tempC - 5f) / 40f, 0.02f, 1f) : 0;
        bar(p, l + 12 * d, barTop, r - 12 * d, barH, barH / 2f, fr, Theme.ORANGE);
    }

    static void clockCard(Painter p, float l, float t, float r, float b, float d, Snap s, float dayFrac) {
        card(p, l, t, r, b, d, Theme.BLUE);
        float w = r - l, h = b - t, hDp = h / d;
        float barH = Math.max(3 * d, h * 0.045f);
        float big = Math.min(h * 0.36f, w * 0.30f);
        float ls = Math.min(10 * d, h * 0.15f);
        boolean roomy = hDp >= 90;
        float midY = t + h * 0.50f - (roomy ? ls * 0.2f : 0);
        float tw = p.textWidth(s.time, big, true);
        if (tw > w - 20 * d) big = big * (w - 20 * d) / tw;
        p.text(s.time, (l + r) / 2f, midY, big, Theme.TXT, Painter.CENTER, true);
        textFit(p, s.date, (l + r) / 2f, midY + ls * 1.75f, ls, Theme.LABEL, Painter.CENTER, false, w - 16 * d);
        bar(p, l + 12 * d, b - 9 * d - barH, r - 12 * d, barH, barH / 2f, dayFrac, Theme.BLUE);
    }

    static void cpuCard(Painter p, float l, float t, float r, float b, float d, Snap s) {
        card(p, l, t, r, b, d, Theme.CPU);
        float w = r - l, h = b - t;
        float ts = Math.min(10.5f * d, h * 0.16f);
        title(p, "المعالج", l, t, r, d, ts);
        float big = Math.min(h * 0.30f, w * 0.26f);
        boolean hasLoad = s.cpu >= 0;
        boolean hasFreq = !hasLoad && s.cpuFreqMhz > 0;
        String v = hasLoad ? String.valueOf(Math.round(s.cpu))
                : (hasFreq ? String.format(Locale.US, "%.1f", s.cpuFreqMhz / 1000.0) : "--");
        float base = t + ts * 1.9f + big * 0.95f;
        p.text(v, l + 12 * d, base, big, Theme.TXT, Painter.LEFT, true);
        float tw = p.textWidth(v, big, true);
        if (hasLoad) {
            p.text("%", l + 12 * d + tw + 0.5f * d, base, big * 0.42f, Theme.LABEL, Painter.LEFT, true);
        } else if (hasFreq) {
            p.text("GHz", l + 12 * d + tw + 0.5f * d, base, big * 0.34f, Theme.LABEL, Painter.LEFT, true);
            if (s.cpuCores > 0) {
                String cores = s.cpuCores + " أنوية";
                textFit(p, cores, r - 12 * d, base, big * 0.30f, Theme.LABEL, Painter.RIGHT, false, w * 0.34f);
            }
            if (s.cpuMaxMhz > 0) {
                float f = Fmt.clamp((float) s.cpuFreqMhz / s.cpuMaxMhz, 0.02f, 1f);
                float bh = Math.max(3 * d, h * 0.045f);
                bar(p, l + 12 * d, b - 9 * d - bh, r - 12 * d, bh, bh / 2f, f, Theme.CPU);
            }
            return;
        }
        float top = t + h * 0.56f, bot = b - 9 * d;
        float[] sp = s.spark;
        if (sp.length >= 2) {
            int n = sp.length;
            float stepX = (r - l - 24 * d) / (n - 1);
            float[] pts = new float[n * 2 + 2];
            for (int i = 0; i < n; i++) {
                pts[i * 2] = l + 12 * d + stepX * i;
                pts[i * 2 + 1] = bot - (bot - top) * Fmt.clamp(sp[i] / 100f, 0, 1);
            }
            pts[n * 2] = l + 12 * d + stepX * (n - 1);
            pts[n * 2 + 1] = bot;
            float[] fill = new float[pts.length + 2];
            System.arraycopy(pts, 0, fill, 0, pts.length);
            fill[pts.length] = l + 12 * d;
            fill[pts.length + 1] = bot;
            p.fillPolygonGradient(fill, Theme.withAlpha(Theme.CPU, 110), Theme.withAlpha(Theme.CPU, 0));
            p.polyline(pts, Math.max(1.6f, 1.6f * d), Theme.CPU_HI);
        }
    }

    static void stepsCard(Painter p, float l, float t, float r, float b, float d, Snap s) {
        float frac = s.steps < 0 ? 0 : Fmt.clamp((float) s.steps / s.stepGoal, 0, 1);
        String v = s.steps < 0 ? "--" : String.valueOf(s.steps);
        ringCard(p, l, t, r, b, d, "الخطوات", v, null, "من " + s.stepGoal, null, frac, Theme.STEPS, Theme.STEPS_HI);
    }

    static void battCard(Painter p, float l, float t, float r, float b, float d, Snap s) {
        // while charging the amps and watts sit next to the bolt, so the line under the ring is free for the heat
        String sub = s.charging ? "" : (s.battCurrent == null ? "" : s.battCurrent);
        String sub2 = s.battTempTenths > -90 ? "حرارة البطارية " + Fmt.deg(s.battTempTenths) : "";
        float frac = s.batt < 0 ? 0 : s.batt / 100f;
        int from = s.batt >= 0 && s.batt <= 15 ? Theme.RED : Theme.BATT;
        int to = s.batt >= 0 && s.batt <= 15 ? Theme.ORANGE : Theme.BATT_HI;
        ringCard(p, l, t, r, b, d, "البطارية", s.batt < 0 ? "--" : String.valueOf(s.batt), "%", sub, sub2, frac, from, to);
        if (s.charging) chargeMark(p, l, t, r, b, d, s);
    }

    /** lit while the phone is charging: the bolt, then the live amps and watts beside it */
    static void chargeMark(Painter p, float l, float t, float r, float b, float d, Snap s) {
        float h = b - t;
        float ts = Math.min(10.5f * d, h * 0.16f);
        float cy = t + ts * 0.95f;
        float bw = Math.max(6.5f * d, h * 0.075f), bh = Math.max(11 * d, h * 0.125f);
        float bx = l + 12 * d;
        float[] bolt = {
                bx + bw * 0.62f, cy - bh * 0.52f,
                bx + bw * 0.02f, cy + bh * 0.06f,
                bx + bw * 0.44f, cy + bh * 0.06f,
                bx + bw * 0.34f, cy + bh * 0.52f,
                bx + bw * 0.98f, cy - bh * 0.10f,
                bx + bw * 0.52f, cy - bh * 0.10f
        };
        p.fillPolygon(bolt, Theme.BATT_HI);
        float fs = Math.min(9.5f * d, h * 0.14f);
        float sx = bx + bw + 5 * d;
        String amps = s.battAmps == null ? "" : s.battAmps;
        String watts = s.battWatts == null ? "" : s.battWatts;
        boolean known = !amps.isEmpty() || !watts.isEmpty();
        String line;
        if (!amps.isEmpty() && !watts.isEmpty()) line = amps + " · " + watts;
        else if (!amps.isEmpty()) line = amps;
        else if (!watts.isEmpty()) line = watts;
        else line = "القراءة مش متاحة";
        textFit(p, line, sx, cy + fs * 0.34f, fs, known ? Theme.BATT_HI : Theme.DIM, Painter.LEFT, false,
                Math.max(0, r - sx - 12 * d));
    }

    static void ramCard(Painter p, float l, float t, float r, float b, float d, Snap s) {
        float frac = (s.ramTotal > 0) ? (float) s.ramUsed / s.ramTotal : 0;
        String v = s.ramTotal > 0 ? String.format(Locale.US, "%.1f", s.ramUsed / 1073741824.0) : "--";
        String sub = s.ramTotal > 0 ? String.format(Locale.US, "من %.0f GB", s.ramTotal / 1073741824.0) : "";
        ringCard(p, l, t, r, b, d, "الرام", v, "GB", sub, null, frac, Theme.RAM, Theme.RAM_HI);
    }

    static void storCard(Painter p, float l, float t, float r, float b, float d, Snap s) {
        float frac = (s.storTotal > 0) ? (float) s.storUsed / s.storTotal : 0;
        String v = s.storTotal > 0 ? String.valueOf(Math.round(frac * 100)) : "--";
        String sub = s.storTotal > 0
                ? String.format(Locale.US, "%.0f / %.0f GB", s.storUsed / 1073741824.0, s.storTotal / 1073741824.0) : "";
        ringCard(p, l, t, r, b, d, "التخزين", v, "%", sub, null, frac, Theme.STOR, Theme.STOR_HI);
    }
}
