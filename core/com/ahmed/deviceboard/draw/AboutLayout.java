package com.ahmed.deviceboard.draw;

/** "عن التطبيق": the logo, the build, and how to reach him. One shape for every app he ships. */
public class AboutLayout {

    public static class Hit {
        public float[] back, phone, mail, repo;
    }

    static final float M = 12, G = 10, ROW = 46, PAD = 16;

    static float[] rect(float l, float t, float r, float b) { return new float[]{l, t, r, b}; }

    public static float height(Snap s, float w, float d) {
        float m = M * d;
        float card1 = PAD * d + 96 * d + 14 * d + 26 * d + 8 * d + 18 * d + PAD * d;
        float card2 = PAD * d + 5 * ROW * d + PAD * d;
        return m + 52 * d + card1 + G * d + card2 + 24 * d;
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
        p.text("عن التطبيق", r - 2 * br - 14 * d, y + 26 * d, 20 * d, Theme.TXT, Painter.RIGHT, true);
        y += 52 * d;

        // ---- the logo, its name, and this build
        float card1 = PAD * d + 96 * d + 14 * d + 26 * d + 8 * d + 18 * d + PAD * d;
        p.fillRoundRect(l, y, r, y + card1, 16 * d, Theme.CARD);
        float lg = 96 * d, lgx = (l + r) / 2f - lg / 2f, lgy = y + PAD * d;
        if (s.logo != null) {
            p.image(s.logo, lgx, lgy, lgx + lg, lgy + lg);
        } else {
            p.fillRoundRect(lgx, lgy, lgx + lg, lgy + lg, 24 * d, Theme.CARD_HI);
            p.text("MY PRO", (l + r) / 2f, lgy + lg * 0.48f, 15 * d, Theme.LABEL, Painter.CENTER, true);
            p.text("PANEL", (l + r) / 2f, lgy + lg * 0.68f, 15 * d, Theme.LABEL, Painter.CENTER, true);
        }
        float ny = lgy + lg + 14 * d;
        p.text("MY PRO PANEL", (l + r) / 2f, ny + 20 * d, 20 * d, Theme.TXT, Painter.CENTER, true);
        p.text("الإصدار " + (s.installedVersion.isEmpty() ? "--" : s.installedVersion),
                (l + r) / 2f, ny + 42 * d, 13 * d, Theme.LABEL, Painter.CENTER, false);
        y += card1 + g;

        // ---- who made it and how to reach him
        float card2 = PAD * d + 5 * ROW * d + PAD * d;
        p.fillRoundRect(l, y, r, y + card2, 16 * d, Theme.CARD);
        float ry = y + PAD * d;
        String[] an = {"تصميم", "المكان", "موبايل", "الإيميل", "GitHub"};
        String[] av = {"المحاسب القانوني أحمد توفيق", "الإسكندرية", "01270180195",
                "ebnalex@gmail.com", "tefaalexandria/my-pro-panel"};
        boolean[] link = {false, false, true, true, true};
        for (int i = 0; i < an.length; i++) {
            p.text(an[i], r - PAD * d, ry + 28 * d, 13.5f * d, Theme.LABEL, Painter.RIGHT, false);
            Cards.textFit(p, av[i], l + PAD * d, ry + 28 * d, 13.5f * d,
                    link[i] ? Theme.BLUE : Theme.TXT, Painter.LEFT, true, (r - l) * 0.58f);
            float[] row = rect(l, ry, r, ry + ROW * d);
            if (i == 2) hit.phone = row;
            else if (i == 3) hit.mail = row;
            else if (i == 4) hit.repo = row;
            if (i < an.length - 1) {
                p.line(l + PAD * d, ry + ROW * d, r - PAD * d, ry + ROW * d, 1f * d, Theme.withAlpha(Theme.EDGE, 140));
            }
            ry += ROW * d;
        }
        return hit;
    }
}
