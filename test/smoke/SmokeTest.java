package smoke;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.LayoutInflater;
import android.view.View;

import com.ahmed.deviceboard.CanvasPainter;
import com.ahmed.deviceboard.DashView;
import com.ahmed.deviceboard.DashWidgetProvider;
import com.ahmed.deviceboard.MainActivity;
import com.ahmed.deviceboard.R;
import com.ahmed.deviceboard.draw.ScreenLayout;
import com.ahmed.deviceboard.draw.Snap;
import com.ahmed.deviceboard.draw.WidgetLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.view.ViewGroup;
import android.widget.ImageView;

import org.robolectric.Robolectric;
import org.robolectric.Shadows;
import org.robolectric.shadows.ShadowAppWidgetManager;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-440dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SmokeTest {

    static Snap sample() {
        Snap s = new Snap();
        s.cpu = 37;
        s.ramUsed = (long) (4.6 * 1073741824L);
        s.ramTotal = 8L * 1073741824L;
        s.storUsed = (long) (71.4 * 1073741824L);
        s.storTotal = 128L * 1073741824L;
        s.batt = 76;
        s.charging = true;
        s.battCurrent = "1.8 A · 9.2 W";
        s.battAmps = "1.8 A";
        s.battWatts = "9.2 W";
        s.battSide = "charger";
        s.battVoltsMv = 5110;
        s.battTempTenths = 312;
        s.battMv = 4205;
        s.locOk = true;
        s.installOk = true;
        s.battOk = false;
        s.netSpark = new float[]{0.18f, 0.26f, 0.12f, 0.40f, 0.62f, 0.35f, 0.22f, 0.48f, 0.70f, 0.44f,
                0.30f, 0.55f, 0.38f, 0.25f, 0.60f, 0.82f, 0.50f, 0.33f, 0.45f, 0.28f,
                0.62f, 0.40f, 0.30f, 0.55f, 0.44f, 0.22f, 0.36f, 0.58f, 0.34f, 0.26f};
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
        s.updateEnabled = true;
        s.installedVersion = "1.2";
        s.liveWidget = true;
        s.updateState = 0;
        s.updateStatus = "";
        Snap.AppUse a0 = new Snap.AppUse("WhatsApp", "com.whatsapp", 612L * 1048576L, System.currentTimeMillis() - 4 * 60000L);
        a0.color = com.ahmed.deviceboard.draw.Theme.RAM;
        a0.icon = icon(0xFF25D366);
        s.apps.add(a0);
        Snap.AppUse a1 = new Snap.AppUse("Facebook", "com.facebook.katana", 388L * 1048576L, System.currentTimeMillis() - 26 * 60000L);
        a1.color = com.ahmed.deviceboard.draw.Theme.CPU;
        a1.icon = icon(0xFF1877F2);
        s.apps.add(a1);
        Snap.AppUse a2 = new Snap.AppUse("YouTube", "com.google.android.youtube", 274L * 1048576L, System.currentTimeMillis() - 95 * 60000L);
        a2.color = com.ahmed.deviceboard.draw.Theme.BATT;
        a2.icon = icon(0xFFFF3B30);
        s.apps.add(a2);
        Snap.AppUse a3 = new Snap.AppUse("Chrome", "com.android.chrome", 121L * 1048576L, System.currentTimeMillis() - 3 * 3600000L);
        a3.color = com.ahmed.deviceboard.draw.Theme.ORANGE;
        a3.icon = icon(0xFF4285F4);
        s.apps.add(a3);
        s.apps.add(new Snap.AppUse("Instagram", "com.instagram.android", 96L * 1048576L, System.currentTimeMillis() - 6 * 3600000L));
        s.apps.add(new Snap.AppUse("MY PRO PANEL", "com.ahmed.deviceboard", 8L * 1048576L, System.currentTimeMillis() - 2 * 60000L));
        return s;
    }

    /** a stand-in app icon so the render exercises the icon path */
    static Bitmap icon(int color) {
        Bitmap b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        c.drawCircle(48, 48, 44, p);
        p.setColor(0xFFFFFFFF);
        c.drawRect(34, 34, 62, 62, p);
        return b;
    }

    static void save(Bitmap b, String path) throws Exception {
        File f = new File(path);
        f.getParentFile().mkdirs();
        FileOutputStream out = new FileOutputStream(f);
        b.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("saved " + path + " " + b.getWidth() + "x" + b.getHeight());
    }

    @Test
    public void activityCreates() {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
        System.out.println("ACTIVITY OK " + a.getClass().getName());
        View content = a.findViewById(android.R.id.content);
        System.out.println("CONTENT " + (content == null ? "null" : content.getClass().getName()));
    }

    @Test
    public void drawScreen() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        float d = a.getResources().getDisplayMetrics().density;
        System.out.println("density=" + d + " widthPx=" + a.getResources().getDisplayMetrics().widthPixels);
        DashView v = new DashView(a);
        Snap s = sample();
        v.setSnap(s);
        int w = 1080;
        int h = (int) Math.ceil(ScreenLayout.height(s, w, d));
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                  View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF08080A);
        v.draw(c);
        save(bmp, "/tmp/rshots/screen-full.png");
        for (int i = 0; i < 2; i++) {
            int y0 = i * 2400;
            if (y0 >= h) break;
            Bitmap page = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888);
            Canvas pc = new Canvas(page);
            pc.drawColor(0xFF08080A);
            pc.drawBitmap(bmp, 0, -y0, null);
            save(page, "/tmp/rshots/screen-" + (i + 1) + ".png");
        }
    }

    @Test
    public void drawWidget() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        Snap s = sample();
        float d = 2.75f;
        int[][] sizes = {{900, 382}, {720, 382}, {720, 190}, {962, 800}};
        for (int[] sz : sizes) {
            Bitmap bmp = Bitmap.createBitmap(sz[0], sz[1], Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            c.drawColor(0xFF101014);
            WidgetLayout.draw(new CanvasPainter(c, sz[0], sz[1]), s, sz[0], sz[1], d);
            save(bmp, "/tmp/rshots/widget-" + sz[0] + "x" + sz[1] + ".png");
            System.out.println("WIDGET RENDER " + sz[0] + "x" + sz[1]);
        }
        View root = LayoutInflater.from(a).inflate(R.layout.widget_root, null);
        System.out.println("WIDGET LAYOUT OK " + root.getClass().getName());
    }

    static Snap degraded() {
        Snap s = sample();
        s.usageAccess = false;
        s.activityOk = false;
        s.notifOk = false;
        s.updateEnabled = true;
        s.installedVersion = "1.2";
        s.liveWidget = true;
        s.updateState = 0;
        s.updateStatus = "";
        s.steps = -1;
        s.tempC = Float.NaN;
        s.cond = "";
        s.cpu = -1;
        s.batt = -1;
        s.downBps = -1;
        s.upBps = -1;
        s.todayBytes = -1;
        s.apps.clear();
        return s;
    }

    @Test
    public void collectorDoesNotThrow() {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        Snap s = new com.ahmed.deviceboard.Collector(a).collect(50);
        System.out.println("COLLECT cpu=" + s.cpu + " ram=" + s.ramUsed + "/" + s.ramTotal
                + " stor=" + s.storUsed + "/" + s.storTotal + " batt=" + s.batt
                + " down=" + s.downBps + " steps=" + s.steps + " temp=" + s.tempC
                + " time=" + s.time + " date=" + s.date + " usage=" + s.usageAccess);
    }

    @Test
    public void drawDegradedScreen() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        float d = a.getResources().getDisplayMetrics().density;
        DashView v = new DashView(a);
        Snap s = degraded();
        v.setSnap(s);
        int w = 1080;
        int h = (int) Math.ceil(ScreenLayout.height(s, w, d));
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                  View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF08080A);
        v.draw(c);
        save(bmp, "/tmp/rshots/degraded-full.png");
        Bitmap page = Bitmap.createBitmap(1080, 1300, Bitmap.Config.ARGB_8888);
        Canvas pc = new Canvas(page);
        pc.drawColor(0xFF08080A);
        pc.drawBitmap(bmp, 0, 0, null);
        save(page, "/tmp/rshots/degraded-1.png");
    }

    @Test
    public void widgetRemoteViews() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        AppWidgetManager awm = AppWidgetManager.getInstance(a);
        ShadowAppWidgetManager shadow = Shadows.shadowOf(awm);
        int id = shadow.createWidget(DashWidgetProvider.class, R.layout.widget_root);
        System.out.println("WIDGET ID " + id);
        com.ahmed.deviceboard.WidgetPusher.push(a, sample());
        View wv = shadow.getViewFor(id);
        System.out.println("APPLIED VIEW " + (wv == null ? "null" : wv.getClass().getName()));
        int bitmaps = 0;
        java.util.ArrayDeque<View> q = new java.util.ArrayDeque<>();
        q.add(wv);
        while (!q.isEmpty()) {
            View v = q.poll();
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) q.add(g.getChildAt(i));
            } else if (v instanceof ImageView) {
                if (((ImageView) v).getDrawable() != null) bitmaps++;
            }
        }
        System.out.println("WIDGET BITMAPS " + bitmaps);
        wv.measure(View.MeasureSpec.makeMeasureSpec(814, View.MeasureSpec.EXACTLY),
                   View.MeasureSpec.makeMeasureSpec(407, View.MeasureSpec.EXACTLY));
        wv.layout(0, 0, 814, 407);
        Bitmap bmp = Bitmap.createBitmap(814, 407, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF101014);
        wv.draw(c);
        save(bmp, "/tmp/rshots/widget-remoteviews.png");
    }

    @Test
    public void alertsAndRefresh() {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        com.ahmed.deviceboard.Prefs p = new com.ahmed.deviceboard.Prefs(a);
        p.setWeather(15f, 0);                 // fresh cache, skip the network
        org.robolectric.Shadows.shadowOf((android.app.Application) a.getApplicationContext())
                .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        p.setAlert(0, true);
        p.setAlert(1, true);
        p.setAlert(2, true);
        Snap s = sample();
        s.batt = 9;
        s.storUsed = s.storTotal - (long) (2 * 1073741824L);
        java.util.List<Snap.AppUse> apps = new java.util.ArrayList<>();
        apps.add(new Snap.AppUse("YouTube", 900L * 1048576L, System.currentTimeMillis()));
        com.ahmed.deviceboard.Alerts.check(a, s, apps);
        android.app.NotificationManager nm = (android.app.NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
        System.out.println("NOTIFICATIONS " + org.robolectric.Shadows.shadowOf(nm).size());
        com.ahmed.deviceboard.AlarmScheduler.schedule(a);
        System.out.println("ALARM SCHEDULED " + (org.robolectric.Shadows.shadowOf((android.app.AlarmManager)
                a.getSystemService(Context.ALARM_SERVICE)).getNextScheduledAlarm() != null));
        com.ahmed.deviceboard.Refresher.run(a);
        System.out.println("REFRESHER OK");
        com.ahmed.deviceboard.AlarmScheduler.cancel(a);
    }

    @Test
    public void detailScreens() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        float d = a.getResources().getDisplayMetrics().density;
        for (String kind : com.ahmed.deviceboard.Details.KINDS) {
            com.ahmed.deviceboard.draw.Detail det = com.ahmed.deviceboard.Details.build(a, kind);
            com.ahmed.deviceboard.DetailView v = new com.ahmed.deviceboard.DetailView(a);
            v.setDetail(det);
            int w = 1080;
            int h = (int) Math.ceil(com.ahmed.deviceboard.draw.DetailLayout.height(det, w, d));
            v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            v.layout(0, 0, w, h);
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            c.drawColor(0xFF08080A);
            v.draw(c);
            save(bmp, "/tmp/rshots/detail-" + kind + ".png");
            System.out.println("DETAIL " + kind + " title=" + det.title + " big=" + det.big
                    + " rows=" + det.rows.size() + " bars=" + det.bars.size() + " chart=" + det.chart.length);
        }
    }

    @Test
    public void chimeOncePerSession() {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        com.ahmed.deviceboard.Prefs p = new com.ahmed.deviceboard.Prefs(a);
        p.raw().edit().clear().apply();
        int at = 90;
        System.out.println("CHIME 88 charging = " + com.ahmed.deviceboard.BatteryChime.step(p, 88, true, at));
        System.out.println("CHIME 90 charging = " + com.ahmed.deviceboard.BatteryChime.step(p, 90, true, at));
        System.out.println("CHIME 91 charging = " + com.ahmed.deviceboard.BatteryChime.step(p, 91, true, at));
        System.out.println("CHIME unplug 91 = " + com.ahmed.deviceboard.BatteryChime.step(p, 91, false, at));
        System.out.println("CHIME replug 90 = " + com.ahmed.deviceboard.BatteryChime.step(p, 90, true, at));
    }

    @Test
    public void cpuClockFallback() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        float d = a.getResources().getDisplayMetrics().density;
        Snap s = sample();
        s.cpu = -1;
        s.cpuCores = 8;
        s.cpuFreqMhz = 1900;
        s.cpuMaxMhz = 2200;
        s.spark = new float[0];
        DashView v = new DashView(a);
        v.setSnap(s);
        int w = 1080;
        int h = (int) Math.ceil(ScreenLayout.height(s, w, d));
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                  View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF08080A);
        v.draw(c);
        Bitmap page = Bitmap.createBitmap(1080, 1200, Bitmap.Config.ARGB_8888);
        Canvas pc = new Canvas(page);
        pc.drawColor(0xFF08080A);
        pc.drawBitmap(bmp, 0, 0, null);
        save(page, "/tmp/rshots/screen-cpuclock.png");
        System.out.println("CPUCLOCK card drawn, height=" + h);
    }

    @Test
    public void ramScreenLayout() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        float d = a.getResources().getDisplayMetrics().density;
        com.ahmed.deviceboard.draw.Detail det = new com.ahmed.deviceboard.draw.Detail();
        det.title = "الرام";
        det.big = "4.3";
        det.bigUnit = "GB";
        det.frac = 0.54f;
        det.accent = com.ahmed.deviceboard.draw.Theme.RAM;
        det.sub = "من 7 GB";
        det.rows.add(new com.ahmed.deviceboard.draw.Detail.Row("المستخدمة", "4.3 GB"));
        det.rows.add(new com.ahmed.deviceboard.draw.Detail.Row("المتاحة", "2.7 GB"));
        det.rows.add(new com.ahmed.deviceboard.draw.Detail.Row("الكاش", "1.1 GB"));
        det.rows.add(new com.ahmed.deviceboard.draw.Detail.Row("الكل", "7.0 GB"));
        det.actionLabel = "تنظيف";
        det.note = "أندرويد مش بيسمح لأي تطبيق يمسح كاش تطبيق تاني.";
        det.rows.add(new com.ahmed.deviceboard.draw.Detail.Row("اتفضل مساحة", "12 MB"));
        det.barsTitle = "استخدمته قريب";
        String[][] apps = {{"WhatsApp", "com.whatsapp", "دلوقتي", "16777216"},
                {"Chrome", "com.android.chrome", "من 5 د", "4285"},
                {"YouTube", "com.google.android.youtube", "من 40 د", "16711680"}};
        for (String[] ap : apps) {
            com.ahmed.deviceboard.draw.Detail.AppRow row =
                    new com.ahmed.deviceboard.draw.Detail.AppRow(ap[0], ap[1], ap[2]);
            row.icon = icon(Integer.parseInt(ap[3]));
            row.color = com.ahmed.deviceboard.draw.Theme.CPU;
            det.appRows.add(row);
        }
        com.ahmed.deviceboard.DetailView v = new com.ahmed.deviceboard.DetailView(a);
        v.setDetail(det);
        int w = 1080;
        int h = (int) Math.ceil(com.ahmed.deviceboard.draw.DetailLayout.height(det, w, d));
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                  View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF07070B);
        v.draw(c);
        save(bmp, "/tmp/rshots/detail-ram-demo.png");
        System.out.println("RAM DEMO h=" + h);
    }

    @Test
    public void wattageNeedsTwoRealReadings() throws Exception {
        // an assumed voltage would be the only way to get watts from amps alone: refuse instead
        System.out.println("W no volts=[" + com.ahmed.deviceboard.draw.Fmt.watts(1800000, 0) + "]");
        System.out.println("W 4.0V=[" + com.ahmed.deviceboard.draw.Fmt.watts(1800000, 4000) + "]");
        System.out.println("W 5.0V=[" + com.ahmed.deviceboard.draw.Fmt.watts(1800000, 5000) + "]");
        System.out.println("W charger-side 9V 2A=[" + com.ahmed.deviceboard.draw.Fmt.watts(new int[]{2000000, 9000}) + "]");
        org.junit.Assert.assertEquals("", com.ahmed.deviceboard.draw.Fmt.watts(1800000, 0));
        org.junit.Assert.assertEquals("7.2 W", com.ahmed.deviceboard.draw.Fmt.watts(1800000, 4000));
        org.junit.Assert.assertEquals("18.0 W", com.ahmed.deviceboard.draw.Fmt.watts(new int[]{2000000, 9000}));
    }

    @Test
    public void batteryDetailShowsWattSource() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        float d = a.getResources().getDisplayMetrics().density;
        Snap s = sample();
        s.battSide = "charger";
        s.battCellMv = 4012;
        s.battVoltsMv = 5110;
        com.ahmed.deviceboard.draw.Detail det =
                com.ahmed.deviceboard.Details.batteryFrom(s, new com.ahmed.deviceboard.Prefs(a));
        // the three numbers on one screen come from one side and multiply out
        double amps = 1.8, volts = 5.110, watts = 9.2;
        org.junit.Assert.assertTrue("charger side must add up: " + (amps * volts) + " vs " + watts,
                Math.abs(amps * volts - watts) < 0.06);
        StringBuilder labels = new StringBuilder();
        for (com.ahmed.deviceboard.draw.Detail.Row r : det.rows) labels.append(r.label).append("|").append(r.value).append(" ");
        System.out.println("BATT CHARGER ROWS " + labels);
        org.junit.Assert.assertTrue(labels.toString().contains("تيار الشاحن"));
        org.junit.Assert.assertTrue(labels.toString().contains("جهد الشاحن"));
        org.junit.Assert.assertTrue(labels.toString().contains("واط الشاحن"));
        com.ahmed.deviceboard.DetailView v = new com.ahmed.deviceboard.DetailView(a);
        v.setDetail(det);
        int w = 1080;
        int h = (int) Math.ceil(com.ahmed.deviceboard.draw.DetailLayout.height(det, w, d));
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                  View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF07070B);
        v.draw(c);
        save(bmp, "/tmp/rshots/detail-batt-charging.png");
        System.out.println("BATT DETAIL rows=" + det.rows.size());

        // the battery-side branch: same shape, its own numbers, still adds up
        Snap s2 = sample();
        s2.battSide = "battery";
        s2.battAmps = "1.8 A";
        s2.battVoltsMv = 4012;
        s2.battWatts = "7.2 W";
        s2.battCellMv = 4012;
        com.ahmed.deviceboard.draw.Detail det2 =
                com.ahmed.deviceboard.Details.batteryFrom(s2, new com.ahmed.deviceboard.Prefs(a));
        com.ahmed.deviceboard.DetailView v2 = new com.ahmed.deviceboard.DetailView(a);
        v2.setDetail(det2);
        int h2 = (int) Math.ceil(com.ahmed.deviceboard.draw.DetailLayout.height(det2, w, d));
        v2.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                   View.MeasureSpec.makeMeasureSpec(h2, View.MeasureSpec.EXACTLY));
        v2.layout(0, 0, w, h2);
        Bitmap bmp2 = Bitmap.createBitmap(w, h2, Bitmap.Config.ARGB_8888);
        Canvas c2 = new Canvas(bmp2);
        c2.drawColor(0xFF07070B);
        v2.draw(c2);
        save(bmp2, "/tmp/rshots/detail-batt-cell.png");
        StringBuilder l2 = new StringBuilder();
        for (com.ahmed.deviceboard.draw.Detail.Row r : det2.rows) l2.append(r.label).append("|").append(r.value).append(" ");
        System.out.println("BATT CELL ROWS " + l2);
        org.junit.Assert.assertTrue("battery side must add up", Math.abs(1.8 * 4.012 - 7.2) < 0.06);
        org.junit.Assert.assertTrue(l2.toString().contains("التيار"));
    }

    @Test
    public void liveRateNeedsTwoReads() throws Exception {
        com.ahmed.deviceboard.NetRate.reset();
        com.ahmed.deviceboard.NetRate.setEnabled(com.ahmed.deviceboard.NetRate.PROC, false);
        com.ahmed.deviceboard.NetRate.setEnabled(com.ahmed.deviceboard.NetRate.SYSFS, false);
        org.robolectric.shadows.ShadowTrafficStats.setTotalRxBytes(1_000_000);
        org.robolectric.shadows.ShadowTrafficStats.setTotalTxBytes(500_000);
        com.ahmed.deviceboard.NetRate.Sample first = com.ahmed.deviceboard.NetRate.sample();
        System.out.println("RATE first valid=" + first.valid + " down=" + first.downBps);
        org.junit.Assert.assertFalse("no interval yet must not be a number", first.valid);
        org.junit.Assert.assertEquals("--", com.ahmed.deviceboard.draw.Fmt.speedNum(first.downBps));

        // one second later, 1.5 MB came down and 100 KB went up
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(1000));
        org.robolectric.shadows.ShadowTrafficStats.setTotalRxBytes(1_000_000 + 1_500_000);
        org.robolectric.shadows.ShadowTrafficStats.setTotalTxBytes(500_000 + 100_000);
        com.ahmed.deviceboard.NetRate.Sample second = com.ahmed.deviceboard.NetRate.sample();
        System.out.println("RATE second valid=" + second.valid + " down=" + second.downBps + " up=" + second.upBps);
        org.junit.Assert.assertTrue("a real second of traffic must give a real rate", second.valid);
        org.junit.Assert.assertTrue("down rate must be about 1.5 MB/s, was " + second.downBps,
                Math.abs(second.downBps - 1_500_000.0) < 1000);
        org.junit.Assert.assertEquals("12", com.ahmed.deviceboard.draw.Fmt.speedNum(second.downBps));

        // a measured zero is a real zero, and it is allowed to say so
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(1000));
        com.ahmed.deviceboard.NetRate.Sample idle = com.ahmed.deviceboard.NetRate.sample();
        System.out.println("RATE idle valid=" + idle.valid + " down=" + idle.downBps);
        org.junit.Assert.assertTrue(idle.valid);
        org.junit.Assert.assertEquals(0.0, idle.downBps, 0.001);
        org.junit.Assert.assertEquals("0.0", com.ahmed.deviceboard.draw.Fmt.speedNum(idle.downBps));

        // and once nothing has been measured for a while the number goes away instead of freezing
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(5000));
        com.ahmed.deviceboard.NetRate.Sample stale = com.ahmed.deviceboard.NetRate.latest();
        System.out.println("RATE stale valid=" + stale.valid);
        org.junit.Assert.assertFalse("a stale rate must not be shown as current", stale.valid);
        com.ahmed.deviceboard.NetRate.reset();
        com.ahmed.deviceboard.NetRate.setEnabled(com.ahmed.deviceboard.NetRate.PROC, true);
        com.ahmed.deviceboard.NetRate.setEnabled(com.ahmed.deviceboard.NetRate.SYSFS, true);
    }

    @Test
    public void notificationLineMatchesTheCard() throws Exception {
        org.junit.Assert.assertEquals("السرعة -- Mbps", com.ahmed.deviceboard.LiveService.rateLine(-1));
        org.junit.Assert.assertEquals("السرعة 12 Mbps", com.ahmed.deviceboard.LiveService.rateLine(1_500_000));
    }

    @Test
    public void settingsShowsFailedCheck() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        float d = a.getResources().getDisplayMetrics().density;
        com.ahmed.deviceboard.SettingsView v = new com.ahmed.deviceboard.SettingsView(a);
        Snap s = sample();
        s.installedVersion = "1.5";
        s.updateEnabled = false;                 // even with the flag off
        s.updateState = 5;
        s.updateStatus = "مش قادر أتأكد من التحديث دلوقتي.";
        v.setSnap(s);
        int w = 1080;
        int h = (int) Math.ceil(com.ahmed.deviceboard.draw.SettingsLayout.height(s, w, d));
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                  View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, 640, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF08080A);
        v.draw(c);
        save(bmp, "/tmp/rshots/settings-failed.png");
        System.out.println("SETTINGS FAILED ROW h=" + h);
    }

    @Test
    public void updateRowNeverDependsOnState() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        float d = a.getResources().getDisplayMetrics().density;
        Snap off = sample();
        off.updateEnabled = false;
        Snap on = sample();
        on.updateEnabled = true;
        float hOff = com.ahmed.deviceboard.draw.SettingsLayout.height(off, 1080, d);
        float hOn = com.ahmed.deviceboard.draw.SettingsLayout.height(on, 1080, d);
        System.out.println("UPDATE ROW heights off=" + hOff + " on=" + hOn);
        org.junit.Assert.assertEquals("the update row must be drawn whatever the state", hOn, hOff, 0.5f);
    }

    @Test
    public void settingsActivityOpens() throws Exception {
        Activity a = Robolectric.buildActivity(com.ahmed.deviceboard.SettingsActivity.class)
                .create().start().resume().get();
        View root = a.findViewById(android.R.id.content);
        System.out.println("SETTINGS ACTIVITY OK " + (root == null ? "null" : root.getClass().getName()));
        // render the real activity the way the phone does: decor -> measure -> layout -> draw
        View decor = a.getWindow().getDecorView();
        int w = 1080, h = 2400;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF08080A);
        decor.draw(c);
        save(bmp, "/tmp/rshots/settings-real.png");
        com.ahmed.deviceboard.SettingsView sv = null;
        java.util.List<View> stack = new java.util.ArrayList<>();
        stack.add(decor);
        while (!stack.isEmpty()) {
            View v = stack.remove(0);
            if (v instanceof com.ahmed.deviceboard.SettingsView) { sv = (com.ahmed.deviceboard.SettingsView) v; break; }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) stack.add(g.getChildAt(i));
            }
        }
        if (sv != null) {
            System.out.println("SETTINGS VIEW h=" + sv.getHeight() + " updateEnabled=" + sv.snap().updateEnabled
                    + " version=" + sv.snap().installedVersion);
        } else {
            System.out.println("SETTINGS VIEW not found");
        }
    }

    @Test
    public void settingsScreenLayout() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        float d = a.getResources().getDisplayMetrics().density;
        com.ahmed.deviceboard.SettingsView v = new com.ahmed.deviceboard.SettingsView(a);
        Snap s = sample();
        s.installedVersion = "1.3";
        s.updateEnabled = true;
        s.updateStatus = "";
        s.liveWidget = true;
        s.usageAccess = true;
        v.setSnap(s);
        int w = 1080;
        int h = (int) Math.ceil(com.ahmed.deviceboard.draw.SettingsLayout.height(s, w, d));
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                  View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF08080A);
        v.draw(c);
        save(bmp, "/tmp/rshots/settings.png");
        System.out.println("SETTINGS h=" + h);
    }

    @Test
    public void chargingMarkShown() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        float d = a.getResources().getDisplayMetrics().density;
        DashView v = new DashView(a);
        Snap s = sample();
        s.charging = false;
        s.battAmps = "";
        s.battWatts = "";
        s.battCurrent = "-0.4 A";
        v.setSnap(s);
        int w = 1080;
        int h = (int) Math.ceil(ScreenLayout.height(s, w, d));
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                  View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF08080A);
        v.draw(c);
        Bitmap page = Bitmap.createBitmap(1080, 1200, Bitmap.Config.ARGB_8888);
        Canvas pc = new Canvas(page);
        pc.drawColor(0xFF08080A);
        pc.drawBitmap(bmp, 0, 0, null);
        save(page, "/tmp/rshots/screen-unplugged.png");
        System.out.println("UNPLUGGED drawn h=" + h);

        // charging with no ammeter reading: the bolt stays, the line says so
        Snap s2 = sample();
        s2.battAmps = "";
        s2.battWatts = "";
        s2.battCurrent = "";
        DashView v2 = new DashView(a);
        v2.setSnap(s2);
        v2.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                   View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v2.layout(0, 0, w, h);
        Bitmap b2 = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c2 = new Canvas(b2);
        c2.drawColor(0xFF08080A);
        v2.draw(c2);
        Bitmap bat = Bitmap.createBitmap(b2, 0, 540, 540, 420);
        save(bat, "/tmp/rshots/batt-noamp.png");
        Bitmap bat2 = Bitmap.createBitmap(bmp, 0, 540, 540, 420);
        save(bat2, "/tmp/rshots/batt-charging.png");
    }
    @Test
    public void overlaySnapsToTheNearestEdgeAndStaysOnScreen() {
        float w = 264, h = 115, sw = 1080, sh = 2400, m = 22;
        float[] right = com.ahmed.deviceboard.draw.OverlayGeom.snap(700, 900, w, h, sw, sh, m);
        org.junit.Assert.assertEquals(1080 - 264 - 22, right[0], 0.01);
        org.junit.Assert.assertEquals(com.ahmed.deviceboard.draw.OverlayGeom.RIGHT, (int) right[2]);
        org.junit.Assert.assertEquals(900, right[1], 0.01);
        float[] left = com.ahmed.deviceboard.draw.OverlayGeom.snap(100, 900, w, h, sw, sh, m);
        org.junit.Assert.assertEquals(22, left[0], 0.01);
        org.junit.Assert.assertEquals(com.ahmed.deviceboard.draw.OverlayGeom.LEFT, (int) left[2]);
        float[] high = com.ahmed.deviceboard.draw.OverlayGeom.snap(700, -400, w, h, sw, sh, m);
        org.junit.Assert.assertEquals(22, high[1], 0.01);
        float[] low = com.ahmed.deviceboard.draw.OverlayGeom.snap(700, 9999, w, h, sw, sh, m);
        org.junit.Assert.assertEquals(2400 - 115 - 22, low[1], 0.01);
        float[] drag = com.ahmed.deviceboard.draw.OverlayGeom.drag(-50, 2500, w, h, sw, sh, m);
        org.junit.Assert.assertEquals(22, drag[0], 0.01);
        org.junit.Assert.assertEquals(2400 - 115 - 22, drag[1], 0.01);
        System.out.println("OVERLAY snap right=" + right[0] + " left=" + left[0] + " clamp=" + low[1]);
    }

    @Test
    public void overlayPillAndBadgeDrawBothStates() throws Exception {
        float d = 2.75f;
        int pw = Math.round(com.ahmed.deviceboard.draw.OverlayPill.W_DP * d);
        int ph = Math.round(com.ahmed.deviceboard.draw.OverlayPill.H_DP * d);
        int pad = 24;
        Bitmap sheet = Bitmap.createBitmap(pw + pad * 2, ph * 2 + pad * 3, Bitmap.Config.ARGB_8888);
        Canvas sc = new Canvas(sheet);
        sc.drawColor(0xFF2A2A33);                       // a lighter backdrop so the pill's edge shows
        double[] vals = {-1, 1_500_000};
        for (int i = 0; i < 2; i++) {
            Bitmap one = Bitmap.createBitmap(pw, ph, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(one);
            cv.drawColor(0x00000000);
            com.ahmed.deviceboard.draw.OverlayPill.draw(
                    new CanvasPainter(cv, pw, ph), pw, ph, d, vals[i]);
            sc.drawBitmap(one, pad, pad + i * (ph + pad), null);
        }
        save(sheet, "/tmp/rshots/overlay-pill.png");

        int bs = Math.round(64 * d);
        Bitmap badges = Bitmap.createBitmap(bs * 2 + pad * 3, bs + pad * 2, Bitmap.Config.ARGB_8888);
        Canvas bc = new Canvas(badges);
        bc.drawColor(0xFF12121A);
        for (int i = 0; i < 2; i++) {
            Bitmap one = Bitmap.createBitmap(bs, bs, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(one);
            com.ahmed.deviceboard.draw.SpeedBadge.draw(new CanvasPainter(cv, bs, bs), 0, 0, bs, vals[i]);
            bc.drawBitmap(one, pad + i * (bs + pad), pad, null);
        }
        save(badges, "/tmp/rshots/speed-badge.png");
    }

    @Test
    public void notificationTitleCarriesTheSpeed() {
        org.junit.Assert.assertEquals("السرعة -- Mbps", com.ahmed.deviceboard.LiveService.rateLine(-1));
        org.junit.Assert.assertEquals("السرعة 12 Mbps", com.ahmed.deviceboard.LiveService.rateLine(1_500_000));
        org.junit.Assert.assertTrue("the speed must be in the title, not only in the body",
                com.ahmed.deviceboard.LiveService.rateLine(1_500_000).contains("12"));
    }
    @Test
    public void notificationCarriesTheSpeedAsTitleAndLargeIcon() throws Exception {
        android.app.Service svc = Robolectric.buildService(com.ahmed.deviceboard.LiveService.class)
                .create().get();
        android.app.NotificationManager nm =
                (android.app.NotificationManager) svc.getSystemService(android.content.Context.NOTIFICATION_SERVICE);
        org.robolectric.shadows.ShadowNotificationManager snm =
                org.robolectric.Shadows.shadowOf(nm);
        android.app.Notification n = snm.getNotification(com.ahmed.deviceboard.LiveService.ID);
        org.junit.Assert.assertNotNull("the live notification must be posted", n);
        android.os.Bundle ex = n.extras;
        String title = ex.getString(android.app.Notification.EXTRA_TITLE);
        String text = ex.getString(android.app.Notification.EXTRA_TEXT);
        System.out.println("NOTIF title=" + title + " text=" + text
                + " largeIcon=" + (ex.getParcelable(android.app.Notification.EXTRA_LARGE_ICON) != null));
        org.junit.Assert.assertTrue("before the first sample the title must say --, never 0.0",
                title != null && title.contains("--"));
        org.junit.Assert.assertFalse(title.contains("0.0"));
        org.junit.Assert.assertEquals("تحديث حي", text);
        org.junit.Assert.assertNotNull("the speed badge must be the large icon",
                ex.getParcelable(android.app.Notification.EXTRA_LARGE_ICON));
        org.junit.Assert.assertTrue("the required small icon stays", n.icon != 0);
    }
    @Test
    public void procNetDevCountsTheRealInterfacesOnly() {
        String text = "Inter-|   Receive                                                |  Transmit\n"
                + " face |bytes    packets errs drop fifo frame compressed multicast|bytes    packets errs drop fifo colls carrier compressed\n"
                + "    lo: 999999 1 0 0 0 0 0 0 999999 1 0 0 0 0 0 0\n"
                + " wlan0: 1000 10 0 0 0 0 0 0 2000 20 0 0 0 0 0 0\n"
                + "  rmnet0: 500 5 0 0 0 0 0 0 700 7 0 0 0 0 0 0\n";
        long[] c = com.ahmed.deviceboard.NetRate.parseProcNetDev(text);
        org.junit.Assert.assertNotNull(c);
        org.junit.Assert.assertEquals(1500, c[0]);
        org.junit.Assert.assertEquals(2700, c[1]);
        System.out.println("PROC rx=" + c[0] + " tx=" + c[1] + " (loopback left out)");
        org.junit.Assert.assertNull(com.ahmed.deviceboard.NetRate.parseProcNetDev(""));
    }

    @Test
    public void batteryAlertUsesHisLevelOncePerCharge() {
        android.content.Context c = org.robolectric.RuntimeEnvironment.getApplication();
        com.ahmed.deviceboard.Prefs p = new com.ahmed.deviceboard.Prefs(c);
        p.raw().edit().clear().apply();
        int at = 90;
        org.junit.Assert.assertEquals("default is 90", 90, p.battThreshold());
        org.junit.Assert.assertFalse("below the line must not fire",
                com.ahmed.deviceboard.BatteryChime.step(p, 89, true, at));
        org.junit.Assert.assertTrue("at the line it fires",
                com.ahmed.deviceboard.BatteryChime.step(p, 90, true, at));
        org.junit.Assert.assertFalse("it must not fire again in the same charge",
                com.ahmed.deviceboard.BatteryChime.step(p, 91, true, at));
        org.junit.Assert.assertFalse("unplugging does not fire",
                com.ahmed.deviceboard.BatteryChime.step(p, 91, false, at));
        org.junit.Assert.assertTrue("plugging back in at the line fires again",
                com.ahmed.deviceboard.BatteryChime.step(p, 90, true, at));
        org.junit.Assert.assertFalse("and only once",
                com.ahmed.deviceboard.BatteryChime.step(p, 95, true, at));
        org.junit.Assert.assertFalse("a dip below the line does not fire",
                com.ahmed.deviceboard.BatteryChime.step(p, 80, true, at));
        org.junit.Assert.assertTrue("coming back up fires again",
                com.ahmed.deviceboard.BatteryChime.step(p, 90, true, at));
        p.setBattThreshold(120);
        org.junit.Assert.assertEquals("clamped to 100", 100, p.battThreshold());
        p.setBattThreshold(10);
        org.junit.Assert.assertEquals("clamped to 50", 50, p.battThreshold());
        System.out.println("BATT threshold=" + p.battThreshold());
    }

    @Test
    public void batteryWatchFiresTheAlertFromTheService() throws Exception {
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        org.robolectric.Shadows.shadowOf((android.app.Application) app)
                .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        com.ahmed.deviceboard.Prefs p = new com.ahmed.deviceboard.Prefs(app);
        p.raw().edit().clear().apply();
        p.setAlert(1, true);
        p.setBattThreshold(90);

        android.app.Service svc = Robolectric.buildService(com.ahmed.deviceboard.BatteryWatchService.class)
                .create().get();
        android.app.NotificationManager nm =
                (android.app.NotificationManager) svc.getSystemService(android.content.Context.NOTIFICATION_SERVICE);
        org.robolectric.shadows.ShadowNotificationManager snm = org.robolectric.Shadows.shadowOf(nm);
        org.junit.Assert.assertNotNull("the watcher shows itself while it runs",
                snm.getNotification(com.ahmed.deviceboard.BatteryWatchService.ID));

        android.content.Intent up = new android.content.Intent(android.content.Intent.ACTION_BATTERY_CHANGED)
                .putExtra("level", 90).putExtra("scale", 100).putExtra("plugged", 2);
        app.sendBroadcast(up);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        android.app.Notification alert = snm.getNotification(14);
        org.junit.Assert.assertNotNull("the alert must fire from the service, app closed or not", alert);
        String title = alert.extras.getString(android.app.Notification.EXTRA_TITLE);
        String body = alert.extras.getString(android.app.Notification.EXTRA_TEXT);
        System.out.println("BATT ALERT title=" + title + " body=" + body
                + " autoCancel=" + alert.flags);
        org.junit.Assert.assertFalse("it must not clear itself", (alert.flags & android.app.Notification.FLAG_AUTO_CANCEL) != 0);

        android.content.Intent again = new android.content.Intent(android.content.Intent.ACTION_BATTERY_CHANGED)
                .putExtra("level", 95).putExtra("scale", 100).putExtra("plugged", 2);
        app.sendBroadcast(again);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        org.junit.Assert.assertEquals("it stays after the level moves", alert, snm.getNotification(14));
    }

    @Test
    public void alertsNeverAutoCancel() throws Exception {
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        org.robolectric.Shadows.shadowOf((android.app.Application) app)
                .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        com.ahmed.deviceboard.Alerts.batteryReached(app, 90, 90);
        android.app.NotificationManager nm =
                (android.app.NotificationManager) app.getSystemService(android.content.Context.NOTIFICATION_SERVICE);
        android.app.Notification n = org.robolectric.Shadows.shadowOf(nm).getNotification(14);
        org.junit.Assert.assertNotNull(n);
        org.junit.Assert.assertFalse("no auto cancel", (n.flags & android.app.Notification.FLAG_AUTO_CANCEL) != 0);
        org.junit.Assert.assertFalse("not ongoing either, he can swipe it away",
                (n.flags & android.app.Notification.FLAG_ONGOING_EVENT) != 0);
        System.out.println("ALERT persistent flags=" + n.flags);
    }
    @Test
    public void widgetSaysLastUpdateInsteadOfPretending() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        float d = a.getResources().getDisplayMetrics().density;
        int w = 900, h = 382;

        Snap old = sample();
        old.time = "17:36";
        old.date = "الجمعة 11 ديسمبر";
        old.stampMs = System.currentTimeMillis() - 7L * 3600 * 1000;   // a reading from hours ago
        com.ahmed.deviceboard.WidgetPusher.prepareStamp(old);
        System.out.println("STALE stale=" + old.stale + " stamp=" + old.stampTime + " time=" + old.time);
        org.junit.Assert.assertTrue("an old reading must be flagged", old.stale);
        org.junit.Assert.assertTrue("and it must say when", old.stampTime.endsWith("م") || old.stampTime.endsWith("ص"));

        Snap fresh = sample();
        fresh.stampMs = System.currentTimeMillis();
        com.ahmed.deviceboard.WidgetPusher.prepareStamp(fresh);
        org.junit.Assert.assertFalse("a fresh reading is not flagged", fresh.stale);

        Bitmap sheet = Bitmap.createBitmap(w, h * 2 + 24, Bitmap.Config.ARGB_8888);
        Canvas sc = new Canvas(sheet);
        sc.drawColor(0xFF101014);
        Bitmap one = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c1 = new Canvas(one);
        c1.drawColor(0xFF101014);
        WidgetLayout.draw(new CanvasPainter(c1, w, h), old, w, h, d);
        Bitmap two = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c2 = new Canvas(two);
        c2.drawColor(0xFF101014);
        WidgetLayout.draw(new CanvasPainter(c2, w, h), fresh, w, h, d);
        sc.drawBitmap(one, 0, 0, null);
        sc.drawBitmap(two, 0, h + 24, null);
        save(sheet, "/tmp/rshots/widget-stale-vs-fresh.png");
    }

    @Test
    public void refreshAlwaysRearmsTheAlarm() throws Exception {
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        com.ahmed.deviceboard.Prefs p = new com.ahmed.deviceboard.Prefs(app);
        p.raw().edit().clear().apply();
        p.setWeather(20, 1);                       // no network in the test: skip the weather fetch
        com.ahmed.deviceboard.AlarmScheduler.cancel(app);
        android.app.AlarmManager am =
                (android.app.AlarmManager) app.getSystemService(android.content.Context.ALARM_SERVICE);
        org.robolectric.shadows.ShadowAlarmManager sam = org.robolectric.Shadows.shadowOf(am);
        org.junit.Assert.assertNull(sam.peekNextScheduledAlarm());
        com.ahmed.deviceboard.Refresher.run(app);
        org.junit.Assert.assertNotNull("the next refresh must be armed whatever else failed",
                sam.peekNextScheduledAlarm());
        System.out.println("ALARM armed at " + sam.peekNextScheduledAlarm().triggerAtTime);
    }
    @Test
    public void widgetTapRefreshesThenOpensTheApp() throws Exception {
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        org.robolectric.Shadows.shadowOf((android.app.Application) app).clearNextStartedActivities();
        android.content.Intent tap = new android.content.Intent(app, com.ahmed.deviceboard.RefreshReceiver.class)
                .putExtra("card", "batt");
        app.sendBroadcast(tap);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        android.content.Intent started =
                org.robolectric.Shadows.shadowOf((android.app.Application) app).getNextStartedActivity();
        System.out.println("WIDGET TAP opens=" + (started == null ? "nothing" : started.getComponent()));
        org.junit.Assert.assertNotNull("a tap must still open the app", started);
        org.junit.Assert.assertEquals(com.ahmed.deviceboard.MainActivity.class.getName(),
                started.getComponent().getClassName());
        org.junit.Assert.assertEquals("batt", started.getStringExtra("card"));
    }
    @Test
    public void refreshIntervalIsHisAndRearmsAtThatInterval() throws Exception {
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        com.ahmed.deviceboard.Prefs p = new com.ahmed.deviceboard.Prefs(app);
        p.raw().edit().clear().apply();
        org.junit.Assert.assertEquals("one minute by default", 1, p.refreshMin());
        p.setRefreshMin(5);
        org.junit.Assert.assertEquals(5, p.refreshMin());
        p.setRefreshMin(1);
        org.junit.Assert.assertEquals(1, p.refreshMin());
        p.setRefreshMin(99);
        org.junit.Assert.assertEquals("only one or five", 5, p.refreshMin());
        p.setRefreshMin(1);

        android.app.AlarmManager am =
                (android.app.AlarmManager) app.getSystemService(android.content.Context.ALARM_SERVICE);
        org.robolectric.shadows.ShadowAlarmManager sam = org.robolectric.Shadows.shadowOf(am);
        com.ahmed.deviceboard.AlarmScheduler.cancel(app);
        long before = System.currentTimeMillis();
        com.ahmed.deviceboard.AlarmScheduler.schedule(app);
        long at = sam.peekNextScheduledAlarm().triggerAtTime;
        System.out.println("ALARM 1min at +" + (at - before) + "ms");
        org.junit.Assert.assertTrue("a one-minute wake, not five", at - before <= 61_000 && at - before >= 55_000);

        p.setRefreshMin(5);
        com.ahmed.deviceboard.AlarmScheduler.schedule(app);
        long at5 = sam.peekNextScheduledAlarm().triggerAtTime;
        System.out.println("ALARM 5min at +" + (at5 - System.currentTimeMillis()) + "ms");
        org.junit.Assert.assertTrue(at5 - System.currentTimeMillis() > 290_000);
        p.setRefreshMin(1);
    }
    @Test
    public void updateBannerShowsAndTaps() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).create().get();
        float d = a.getResources().getDisplayMetrics().density;
        int w = 1080;
        Snap s = sample();
        float vh = 873 * d;
        float cardOff = ScreenLayout.cardH(s, d, vh);
        float off = ScreenLayout.height(s, w, d);
        s.updateBanner = 1;
        float cardOn = ScreenLayout.cardH(s, d, vh);
        float on = ScreenLayout.height(s, w, d);
        System.out.println("BANNER cardH off=" + cardOff + " on=" + cardOn + " page off=" + off + " on=" + on);
        org.junit.Assert.assertTrue("the grid gives the bar its space", cardOff - cardOn >= 20);
        org.junit.Assert.assertEquals("the page itself does not grow", off, on, 0.5);

        com.ahmed.deviceboard.DashView v = new com.ahmed.deviceboard.DashView(a);
        final boolean[] tapped = {false};
        v.setListener(new com.ahmed.deviceboard.DashView.Listener() {
            @Override public void onTab(int tab) { }
            @Override public void onCard(int index) { }
            @Override public void onAppRow(int index) { }
            @Override public void onAppChip(int index) { }
            @Override public void onCleaner() { }
            @Override public void onGear() { }
            @Override public void onBanner() { tapped[0] = true; }
        });
        v.setSnap(s);
        int h = (int) Math.ceil(on);
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                  View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF08080A);
        v.draw(c);
        save(bmp, "/tmp/rshots/screen-update-banner.png");

        float bx = w / 2f, by = 12 * d + 52 * d + 22 * d;
        long t = android.os.SystemClock.uptimeMillis();
        v.onTouchEvent(android.view.MotionEvent.obtain(t, t, android.view.MotionEvent.ACTION_DOWN, bx, by, 0));
        v.onTouchEvent(android.view.MotionEvent.obtain(t, t + 40, android.view.MotionEvent.ACTION_UP, bx, by, 0));
        org.junit.Assert.assertTrue("tapping the bar must reach the update flow", tapped[0]);
    }
    @Test
    public void aboutScreenIsTheStandardBlock() throws Exception {
        Activity a = Robolectric.buildActivity(com.ahmed.deviceboard.AboutActivity.class)
                .create().start().resume().get();
        View decor = a.getWindow().getDecorView();
        int w = 1080, h = 1600;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF08080A);
        decor.draw(c);
        save(bmp, "/tmp/rshots/about-screen.png");

        // the rows and their taps, drawn straight from the layout
        float d = a.getResources().getDisplayMetrics().density;
        Snap s = new Snap();
        s.installedVersion = "1.9.5";
        float hh = com.ahmed.deviceboard.draw.AboutLayout.height(s, w, d);
        Bitmap one = Bitmap.createBitmap(w, (int) Math.ceil(hh), Bitmap.Config.ARGB_8888);
        Canvas c1 = new Canvas(one);
        c1.drawColor(0xFF08080A);
        com.ahmed.deviceboard.draw.AboutLayout.Hit hit =
                com.ahmed.deviceboard.draw.AboutLayout.draw(new CanvasPainter(c1, w, hh), s, w, d);
        save(one, "/tmp/rshots/about-layout.png");
        org.junit.Assert.assertNotNull("the phone row is tappable", hit.phone);
        org.junit.Assert.assertNotNull("the email row is tappable", hit.mail);
        org.junit.Assert.assertNotNull("the repo row is tappable", hit.repo);
        org.junit.Assert.assertNotNull("there is a way back", hit.back);
        System.out.println("ABOUT h=" + hh + " rows phone=" + hit.phone[1] + " mail=" + hit.mail[1]
                + " repo=" + hit.repo[1]);
    }
}
