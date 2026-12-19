package com.ahmed.deviceboard.draw;

/** The settings screen behind the gear: alerts, the live widget, the permissions and the update row. */
public class SettingsLayout {

    public static class Hit {
        public float[] back;
        public float[][] switches = new float[3][];
        public float[] liveSwitch;
        public float[] overlaySwitch;
        public float[] battValue;          // the battery alert level, opens the picker
        public float[] refresh;            // the widget refresh interval
        public float[] about;              // opens «عن التطبيق»
        public float[][] permRows = new float[9][];
        public float[] updateButton;
    }

    static final float M = 12, G = 10, ROW = 46;

    static float[] rect(float l, float t, float r, float b) { return new float[]{l, t, r, b}; }

    public static float height(Snap s, float w, float d) {
        float m = M * d, g = G * d;
        float y = m + 52 * d;                          // header
        // the update row is always there and sits first: it is the only way a new build reaches him
        y += 12 * d + 34 * d + (ROW * d + g);
        if (!s.updateStatus.isEmpty()) y += 24 * d;
        y += 12 * d + 34 * d + 3 * (ROW * d + g);      // alerts
        y += 12 * d + 34 * d + 3 * (ROW * d + g) + 22 * d;   // live, floating speed, refresh + note
        y += 12 * d + 34 * d + 9 * (ROW * d + g);      // permissions
        y += 12 * d + 34 * d + (ROW * d + g);          // about
        return y + 24 * d;
    }

    public static Hit draw(Painter p, Snap s, float w, float d) {
        Hit hit = new Hit();
        float m = M * d, g = G * d;
        float l = m, r = w - m;
        float y = m;

        float br = 14 * d, bcx = r - br, bcy = y + 18 * d;
        p.line(bcx + br * 0.45f, bcy - br * 0.62f, bcx - br * 0.42f, bcy, Math.max(1.8f, br * 0.2f), Theme.LABEL);
        p.line(bcx - br * 0.42f, bcy, bcx + br * 0.45f, bcy + br * 0.62f, Math.max(1.8f, br * 0.2f), Theme.LABEL);
        hit.back = rect(bcx - br * 1.6f, bcy - br * 1.6f, bcx + br * 0.9f, bcy + br * 1.6f);
        p.text("الإعدادات", r - 2 * br - 14 * d, y + 26 * d, 20 * d, Theme.TXT, Painter.RIGHT, true);
        y += 52 * d;

        // ---- update, always drawn
        {
            y += 12 * d;
            p.text("التحديث", r, y + 14 * d, 15 * d, Theme.TXT, Painter.RIGHT, true);
            y += 34 * d;
            p.fillRoundRect(l, y, r, y + ROW * d, 14 * d, Theme.CARD);
            Cards.textFit(p, "الإصدار " + s.installedVersion, r - 12 * d, y + 28 * d, 12.5f * d,
                    Theme.LABEL, Painter.RIGHT, false, (r - l) * 0.45f);
            boolean busy = s.updateState == 1 || s.updateState == 3;
            float bw = 124 * d, bh = 32 * d, bx = l + 12 * d, by = y + (ROW * d - bh) / 2f;
            p.fillRoundRect(bx, by, bx + bw, by + bh, 10 * d, busy ? Theme.CARD_HI : Theme.GREEN);
            p.text(busy ? "..." : "ابحث عن تحديث", bx + bw / 2f, by + bh / 2f + 4 * d, 11.5f * d,
                    busy ? Theme.LABEL : 0xFF08210F, Painter.CENTER, true);
            hit.updateButton = rect(bx, y, bx + bw, y + ROW * d);
            y += ROW * d + g;
            if (!s.updateStatus.isEmpty()) {
                int col = s.updateState == 5 ? Theme.ORANGE : (s.updateState == 6 ? Theme.GREEN : Theme.LABEL);
                Cards.textFit(p, s.updateStatus, r, y + 14 * d, 11.5f * d, col, Painter.RIGHT, false, r - l);
                y += 24 * d;                    // its own line, never on top of the next heading
            }
        }

        // ---- alerts
        y += 12 * d;
        p.text("التنبيهات", r, y + 14 * d, 15 * d, Theme.TXT, Painter.RIGHT, true);
        y += 34 * d;
        String[] names = {"استهلاك بيانات عالي", "تنبيه البطارية", "التخزين قرب يتملى"};
        boolean[] vals = {s.alertData, s.alertBatt, s.alertStorage};
        for (int i = 0; i < 3; i++) {
            p.fillRoundRect(l, y, r, y + ROW * d, 14 * d, Theme.CARD);
            p.text(names[i], r - 12 * d, y + 28 * d, 13.5f * d, Theme.TXT, Painter.RIGHT, false);
            float sw = 44 * d, sh = 26 * d;
            float sx = l + 12 * d;
            ScreenLayout.switchDraw(p, sx, y + (ROW * d - sh) / 2f, sx + sw, y + (ROW * d - sh) / 2f + sh, d, vals[i]);
            hit.switches[i] = rect(sx, y, sx + sw, y + ROW * d);
            if (i == 1) {
                // the level he picked, on the row itself, one tap away from the picker
                float vw = 58 * d, vh = 26 * d;
                float vx = sx + sw + 10 * d, vy = y + (ROW * d - vh) / 2f;
                p.fillRoundRect(vx, vy, vx + vw, vy + vh, 9 * d, Theme.CARD_HI);
                p.text(s.battAt + "%", vx + vw / 2f, vy + vh / 2f + 4.2f * d, 12.5f * d,
                        Theme.BLUE, Painter.CENTER, true);
                hit.battValue = rect(vx, y, vx + vw, y + ROW * d);
            }
            y += ROW * d + g;
        }

        // ---- widget live mode
        y += 12 * d;
        p.text("الودجت", r, y + 14 * d, 15 * d, Theme.TXT, Painter.RIGHT, true);
        y += 34 * d;
        p.fillRoundRect(l, y, r, y + ROW * d, 14 * d, Theme.CARD);
        p.text("تحديث حي", r - 12 * d, y + 28 * d, 13.5f * d, Theme.TXT, Painter.RIGHT, false);
        float lw = 44 * d, lh = 26 * d, lx = l + 12 * d, ly = y + (ROW * d - lh) / 2f;
        ScreenLayout.switchDraw(p, lx, ly, lx + lw, ly + lh, d, s.liveWidget);
        hit.liveSwitch = rect(lx, y, lx + lw, y + ROW * d);
        y += ROW * d + g;

        // the floating speed pill: it needs the grant, and it follows the live switch
        p.fillRoundRect(l, y, r, y + ROW * d, 14 * d, Theme.CARD);
        p.text("السرعة العائمة", r - 12 * d, y + 28 * d, 13.5f * d, Theme.TXT, Painter.RIGHT, false);
        float ow = 44 * d, oh = 26 * d, ox = l + 12 * d, oy = y + (ROW * d - oh) / 2f;
        ScreenLayout.switchDraw(p, ox, oy, ox + ow, oy + oh, d, s.overlayOn);
        hit.overlaySwitch = rect(ox, y, ox + ow, y + ROW * d);
        y += ROW * d + g;

        // how often the widget refreshes: one minute keeps it current and costs more battery
        p.fillRoundRect(l, y, r, y + ROW * d, 14 * d, Theme.CARD);
        p.text("التحديث كل", r - 12 * d, y + 28 * d, 13.5f * d, Theme.TXT, Painter.RIGHT, false);
        float vw2 = 92 * d, vh2 = 26 * d;
        float vx2 = l + 12 * d, vy2 = y + (ROW * d - vh2) / 2f;
        p.fillRoundRect(vx2, vy2, vx2 + vw2, vy2 + vh2, 9 * d, Theme.CARD_HI);
        p.text(s.refreshMin <= 1 ? "دقيقة" : "٥ دقايق", vx2 + vw2 / 2f, vy2 + vh2 / 2f + 4.2f * d,
                12.5f * d, Theme.BLUE, Painter.CENTER, true);
        hit.refresh = rect(vx2, y, vx2 + vw2, y + ROW * d);
        y += ROW * d + g;
        Cards.textFit(p, "كل دقيقة بتستهلك بطارية أكتر من ٥ دقايق", r, y + 14 * d, 11.5f * d,
                Theme.LABEL, Painter.RIGHT, false, r - l);
        y += 22 * d;

        // ---- permissions
        y += 12 * d;
        p.text("الأذونات", r, y + 14 * d, 15 * d, Theme.TXT, Painter.RIGHT, true);
        y += 34 * d;
        String[] pn = {"الوصول للاستخدام", "النشاط البدني", "الإشعارات", "الموقع",
                "تثبيت التطبيقات", "البطارية", "التشغيل التلقائي", "الرسم فوق التطبيقات", "تنبيهات دقيقة"};
        boolean[] pv = {s.usageAccess, s.activityOk, s.notifOk, s.locOk, s.installOk, s.battOk, false, s.overlayOk, s.exactOk};
        for (int i = 0; i < 9; i++) {
            p.fillRoundRect(l, y, r, y + ROW * d, 14 * d, Theme.CARD);
            p.text(pn[i], r - 12 * d, y + 28 * d, 13.5f * d, Theme.TXT, Painter.RIGHT, false);
            boolean setup = i == 6;
            String st = setup ? "إعداد" : (pv[i] ? "مفعّل" : "مطلوب");
            int col = setup ? Theme.BLUE : (pv[i] ? Theme.GREEN : Theme.ORANGE);
            p.text(st, l + 12 * d, y + 28 * d, 12.5f * d, col, Painter.LEFT, false);
            hit.permRows[i] = rect(l, y, r, y + ROW * d);
            y += ROW * d + g;
        }

        // ---- about: who made this, how to reach him, and which build this is
        y += 12 * d;
        p.text("حول", r, y + 14 * d, 15 * d, Theme.TXT, Painter.RIGHT, true);
        y += 34 * d;
        p.fillRoundRect(l, y, r, y + ROW * d, 14 * d, Theme.CARD);
        p.text("عن التطبيق", r - 12 * d, y + 28 * d, 13.5f * d, Theme.TXT, Painter.RIGHT, false);
        float chev = 7 * d, chx = l + 14 * d, chy = y + ROW * d / 2f;
        p.line(chx + chev, chy - chev, chx, chy, Math.max(1.6f, 1.5f * d), Theme.LABEL);
        p.line(chx, chy, chx + chev, chy + chev, Math.max(1.6f, 1.5f * d), Theme.LABEL);
        hit.about = rect(l, y, r, y + ROW * d);
        y += ROW * d + g;

        return hit;
    }
}
