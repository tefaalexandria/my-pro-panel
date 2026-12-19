package com.ahmed.deviceboard.draw;

/** The app screen: the gauge grid fills the top of the panel, the per-app data list takes the rest. */
public class ScreenLayout {

    public static class Hit {
        public float[] todayTab, monthTab;
        public float[] gear, cleaner, banner;
        public float[][] cards = new float[7][];      // cpu, ram, stor, batt, net, steps, weather
        public float[][] appRows = new float[0][];
        public float[][] appChips = new float[0][];
        public float dataTop = -1;                    // y of the per-app data list, for the widget deep link
    }

    static final float M = 12, G = 10, APP_ROW = 56, ROW = 46;
    static final float CARD_MIN = 112, CARD_MAX = 190, NET = 0.85f;
    static final float DEFAULT_VH_DP = 873;           // the panel this app is drawn for

    static float[] rect(float l, float t, float r, float b) { return new float[]{l, t, r, b}; }

    static int appCount(Snap s) { return Math.min(10, s.apps.size()); }

    /** the card height that makes the grid fill the top and leaves three app rows under it */
    public static float cardH(Snap s, float d, float vh) {
        float g = G * d;
        float used = M * d + 52 * d                       // header
                + 4 * g                                   // gaps inside and after the grid
                + 12 * d + 34 * d                         // data heading and tabs
                + 3 * (APP_ROW * d + g)                   // three app rows in view
                + 24 * d;                                 // bottom pad
        if (!s.memCleaner.isEmpty()) used += ROW * d + g;
        if (s.updateBanner != 0) used += 44 * d + g;   // the update bar takes its space from the grid
        float card = (vh - used) / (3 + NET);
        return Math.max(CARD_MIN * d, Math.min(card, CARD_MAX * d));
    }

    public static float height(Snap s, float w, float d) { return height(s, w, d, DEFAULT_VH_DP * d); }

    public static float height(Snap s, float w, float d, float vh) {
        float g = G * d, m = M * d, ch = cardH(s, d, vh);
        float y = m + 52 * d + (s.updateBanner != 0 ? 44 * d + g : 0) + 3 * ch + NET * ch + 4 * g;
        if (!s.memCleaner.isEmpty()) y += ROW * d + g;
        y += 12 * d + 34 * d;
        y += (appCount(s) == 0 ? ROW * d + g : appCount(s) * (APP_ROW * d + g));
        return y + 24 * d;
    }

    public static Hit draw(Painter p, Snap s, float w, float d) { return draw(p, s, w, d, DEFAULT_VH_DP * d); }

    public static Hit draw(Painter p, Snap s, float w, float d, float vh) {
        Hit hit = new Hit();
        float m = M * d, g = G * d;
        float l = m, r = w - m;
        float y = m;
        float ch = cardH(s, d, vh);

        float gr = 15 * d, gcx = r - gr, gcy = y + 18 * d;
        gear(p, gcx, gcy, gr, Theme.LABEL);
        hit.gear = rect(gcx - gr * 1.7f, gcy - gr * 1.7f, gcx + gr * 0.6f, gcy + gr * 1.7f);
        p.text("MY PRO PANEL", r - 2 * gr - 12 * d, y + 26 * d, 21 * d, Theme.TXT, Painter.RIGHT, true);
        p.text(s.time + "  " + s.date, l, y + 24 * d, 12.5f * d, Theme.LABEL, Painter.LEFT, false);
        y += 52 * d;

        // a new build says so on the screen he already opens, not only inside the settings
        if (s.updateBanner != 0) {
            float bh = 44 * d;
            int bg = s.updateBanner == 4 ? Theme.ORANGE : (s.updateBanner == 2 ? Theme.CARD_HI : Theme.GREEN);
            int fg = s.updateBanner == 2 ? Theme.TXT : 0xFF08210F;
            p.fillRoundRect(l, y, r, y + bh, 12 * d, bg);
            String txt = s.updateBanner == 1 ? "فيه نسخة جديدة — دوس تحديث"
                    : s.updateBanner == 2 ? "بنزّل التحديث… " + s.updatePct + "%"
                    : s.updateBanner == 3 ? "التنزيل خلص — دوس تثبيت"
                    : "مش قادر أنزّل التحديث — دوس تاني";
            Cards.textFit(p, txt, (l + r) / 2f, y + bh / 2f + 4.6f * d, 14 * d, fg,
                    Painter.CENTER, true, r - l - 24 * d);
            hit.banner = rect(l, y, r, y + bh);
            y += bh + g;
        }

        float colW = (r - l - g) / 2f;
        float rightX = r - colW, leftX = l;
        Cards.cpuCard(p, rightX, y, r, y + ch, d, s);
        hit.cards[0] = rect(rightX, y, r, y + ch);
        Cards.ramCard(p, leftX, y, leftX + colW, y + ch, d, s);
        hit.cards[1] = rect(leftX, y, leftX + colW, y + ch);
        y += ch + g;
        Cards.storCard(p, rightX, y, r, y + ch, d, s);
        hit.cards[2] = rect(rightX, y, r, y + ch);
        Cards.battCard(p, leftX, y, leftX + colW, y + ch, d, s);
        hit.cards[3] = rect(leftX, y, leftX + colW, y + ch);
        y += ch + g;

        float nh = NET * ch;
        Cards.netCard(p, l, y, r, y + nh, d, s);
        hit.cards[4] = rect(l, y, r, y + nh);
        y += nh + g;

        Cards.stepsCard(p, rightX, y, r, y + ch, d, s);
        hit.cards[5] = rect(rightX, y, r, y + ch);
        Cards.weatherCard(p, leftX, y, leftX + colW, y + ch, d, s);
        hit.cards[6] = rect(leftX, y, leftX + colW, y + ch);
        y += ch + g;

        // HyperOS memory cleaner, only when this phone actually has one
        if (!s.memCleaner.isEmpty()) {
            p.fillRoundRect(l, y, r, y + ROW * d, 14 * d, Theme.CARD);
            p.text("تنظيف الذاكرة", r - 12 * d, y + 28 * d, 13.5f * d, Theme.TXT, Painter.RIGHT, false);
            p.text("فتح", l + 12 * d, y + 28 * d, 12.5f * d, Theme.BLUE, Painter.LEFT, false);
            hit.cleaner = rect(l, y, r, y + ROW * d);
            y += ROW * d + g;
        }

        // ---- data section
        y += 12 * d;
        p.text("البيانات", r, y + 14 * d, 15 * d, Theme.TXT, Painter.RIGHT, true);
        float pillW = 64 * d, pillH = 24 * d, pillY = y;
        float monthR = l + 2 * pillW + 6 * d, monthL = monthR - pillW;
        float todayR = monthL - 6 * d, todayL = todayR - pillW;
        boolean todaySel = s.tab == 0;
        pill(p, todayL, pillY, todayR, pillY + pillH, d, "النهاردة", todaySel);
        pill(p, monthL, pillY, monthR, pillY + pillH, d, "الشهر", !todaySel);
        hit.todayTab = rect(todayL, pillY, todayR, pillY + pillH);
        hit.monthTab = rect(monthL, pillY, monthR, pillY + pillH);
        y += 34 * d;
        hit.dataTop = y;

        if (s.apps.isEmpty()) {
            p.fillRoundRect(l, y, r, y + ROW * d, 14 * d, Theme.CARD);
            String msg = s.usageAccess ? "لا يوجد استهلاك مسجّل" : "محتاج إذن الوصول للاستخدام";
            p.text(msg, (l + r) / 2f, y + 28 * d, 12.5f * d, Theme.LABEL, Painter.CENTER, false);
            y += ROW * d + g;
        } else {
            long max = 1;
            for (Snap.AppUse a : s.apps) max = Math.max(max, a.bytes);
            int n = appCount(s);
            hit.appRows = new float[n][];
            hit.appChips = new float[n][];
            for (int i = 0; i < n; i++) {
                Snap.AppUse a = s.apps.get(i);
                float rh = APP_ROW * d;
                p.fillRoundRect(l, y, r, y + rh, 14 * d, Theme.CARD);
                p.strokeRoundRect(l + 0.5f * d, y + 0.5f * d, r - 0.5f * d, y + rh - 0.5f * d, 14 * d,
                        1f * d, Theme.withAlpha(a.color, 60));
                float iconS = 28 * d, iconR = r - 12 * d, iconL = iconR - iconS, iconT = y + 9 * d;
                if (a.icon != null) {
                    p.fillRoundRect(iconL, iconT, iconR, iconT + iconS, 8 * d, Theme.CARD_HI);
                    p.image(a.icon, iconL + 2 * d, iconT + 2 * d, iconR - 2 * d, iconT + iconS - 2 * d);
                }
                Cards.textFit(p, a.name, iconL - 8 * d, y + 24 * d, 13 * d, Theme.TXT, Painter.RIGHT, false, (r - l) * 0.42f);
                if (a.lastUsed > 0) {
                    p.text(Fmt.ago(a.lastUsed, System.currentTimeMillis()), iconL - 8 * d, y + 40 * d, 9.5f * d, Theme.LABEL, Painter.RIGHT, false);
                }
                float cw = 78 * d, chh = 24 * d, cx = l + 10 * d, cy = y + 10 * d;
                p.fillRoundRect(cx, cy, cx + cw, cy + chh, 9 * d, Theme.TRACK);
                p.text("معلومات التطبيق", cx + cw / 2f, cy + chh / 2f + 3.5f * d, 9.5f * d, Theme.TXT, Painter.CENTER, false);
                hit.appChips[i] = rect(cx, cy, cx + cw, cy + chh);
                p.text(Fmt.bytes(a.bytes), cx + cw + 10 * d, cy + chh / 2f + 4.5f * d, 12.5f * d, Theme.TXT, Painter.LEFT, true);
                float fr = (float) a.bytes / max;
                float barL = l + 10 * d, barR = r - 12 * d, barT = y + rh - 11 * d;
                p.fillRoundRect(barL, barT, barR, barT + 3 * d, 1.5f * d, Theme.TRACK);
                if (fr > 0.01f) {
                    p.fillRoundRect(barL, barT, barL + Math.max(6 * d, (barR - barL) * fr), barT + 3 * d, 1.5f * d, a.color);
                }
                hit.appRows[i] = rect(l, y, r, y + rh);
                y += rh + g;
            }
        }
        return hit;
    }

    /** a small gear: a hub, eight teeth and an open centre */
    static void gear(Painter p, float cx, float cy, float rad, int color) {
        p.strokeCircle(cx, cy, rad * 0.62f, Math.max(1.8f, rad * 0.26f), color);
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(i * 45 + 22.5);
            p.line(cx + (float) Math.cos(a) * rad * 0.78f, cy + (float) Math.sin(a) * rad * 0.78f,
                   cx + (float) Math.cos(a) * rad * 1.02f, cy + (float) Math.sin(a) * rad * 1.02f,
                   Math.max(1.6f, rad * 0.26f), color);
        }
    }

    static void pill(Painter p, float l, float t, float r, float b, float d, String s, boolean sel) {
        p.fillRoundRect(l, t, r, b, 12 * d, sel ? Theme.GREEN : Theme.CARD);
        float sz = 11.5f * d;
        p.text(s, (l + r) / 2f, (t + b) / 2f + sz * 0.36f, sz,
                sel ? 0xFF08210F : Theme.LABEL, Painter.CENTER, sel);
    }

    static void switchDraw(Painter p, float l, float t, float r, float b, float d, boolean on) {
        float rad = (b - t) / 2f;
        p.fillRoundRect(l, t, r, b, rad, on ? Theme.GREEN : Theme.TRACK);
        float kx = on ? l + rad : r - rad;
        p.fillCircle(kx, (t + b) / 2f, rad - 2.5f * d, Theme.TXT);
    }
}
