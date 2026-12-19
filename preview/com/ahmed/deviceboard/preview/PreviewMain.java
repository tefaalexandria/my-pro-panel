package com.ahmed.deviceboard.preview;

import com.ahmed.deviceboard.draw.*;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

/** Renders the real layout code to PNGs off-device. Sample values are preview-only. */
public class PreviewMain {
    static final float D = 2.75f;   // Redmi Note 14 4G: 1080x2400 at ~440 dpi

    static Snap sample() {
        Snap s = new Snap();
        s.cpu = 37;
        s.ramUsed = (long) (4.6 * 1073741824L);
        s.ramTotal = 8L * 1073741824L;
        s.storUsed = (long) (71.4 * 1073741824L);
        s.storTotal = 128L * 1073741824L;
        s.batt = 21;
        s.charging = false;
        s.downBps = 12.4e6 / 8;
        s.upBps = 1.2e6 / 8;
        s.todayBytes = (long) (1.83 * 1073741824L);
        s.steps = 146;
        s.tempC = 15;
        s.cond = "صافي";
        s.place = "سيدي جابر";
        s.night = true;
        s.time = "02:34";
        s.date = "الجمعة 11 ديسمبر";
        s.spark = new float[]{12, 18, 9, 26, 31, 22, 14, 28, 40, 33, 25, 19, 34, 44, 30, 21, 27, 38, 29, 35, 41, 24, 17, 29, 37};
        s.usageAccess = true;
        s.activityOk = true;
        s.notifOk = false;
        s.apps.add(new Snap.AppUse("WhatsApp", 612L * 1048576L, System.currentTimeMillis() - 4 * 60000L));
        s.apps.add(new Snap.AppUse("Facebook", 388L * 1048576L, System.currentTimeMillis() - 26 * 60000L));
        s.apps.add(new Snap.AppUse("YouTube", 274L * 1048576L, System.currentTimeMillis() - 95 * 60000L));
        s.apps.add(new Snap.AppUse("Chrome", 121L * 1048576L, System.currentTimeMillis() - 3 * 3600000L));
        s.apps.add(new Snap.AppUse("Instagram", 96L * 1048576L, System.currentTimeMillis() - 6 * 3600000L));
        s.apps.add(new Snap.AppUse("لوحة الجهاز", 8L * 1048576L, System.currentTimeMillis() - 2 * 60000L));
        return s;
    }

    public static void main(String[] a) throws Exception {
        File out = new File(a.length > 0 ? a[0] : "/tmp/preview");
        out.mkdirs();

        // widget 4x2 and 4x3
        int[][] sizes = {{814, 407}, {814, 610}};
        for (int[] sz : sizes) {
            BufferedImage img = new BufferedImage(sz[0], sz[1], BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setColor(new java.awt.Color(0x101014));
            g.fillRect(0, 0, sz[0], sz[1]);
            J2DPainter p = new J2DPainter(g, sz[0], sz[1]);
            WidgetLayout.draw(p, sample(), sz[0], sz[1], D);
            g.dispose();
            ImageIO.write(img, "png", new File(out, "widget-" + sz[0] + "x" + sz[1] + ".png"));
        }

        // app screen: full content then crop to phone pages
        Snap s = sample();
        float w = 1080;
        float hgt = ScreenLayout.height(s, w, D);
        int full = (int) Math.ceil(hgt);
        BufferedImage img = new BufferedImage((int) w, full, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new java.awt.Color(Theme.BG));
        g.fillRect(0, 0, (int) w, full);
        J2DPainter p = new J2DPainter(g, w, full);
        ScreenLayout.draw(p, s, w, D);
        g.dispose();
        ImageIO.write(img, "png", new File(out, "screen-full.png"));
        int pageH = 2400;
        int pages = (int) Math.ceil(full / (float) pageH);
        for (int i = 0; i < pages; i++) {
            int y0 = i * pageH;
            int hh = Math.min(pageH, full - y0);
            BufferedImage pg = new BufferedImage((int) w, pageH, BufferedImage.TYPE_INT_RGB);
            Graphics2D pg2 = pg.createGraphics();
            pg2.setColor(new java.awt.Color(Theme.BG));
            pg2.fillRect(0, 0, (int) w, pageH);
            pg2.drawImage(img, 0, -y0, null);
            pg2.dispose();
            ImageIO.write(pg, "png", new File(out, "screen-" + (i + 1) + ".png"));
        }
        System.out.println("content height px = " + full + "  pages=" + pages);
    }
}
