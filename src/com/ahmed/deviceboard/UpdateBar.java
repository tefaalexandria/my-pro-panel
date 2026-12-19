package com.ahmed.deviceboard;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;

import com.ahmed.deviceboard.draw.Snap;

import java.io.File;

/**
 * The update bar on the panel: one light check when the app opens, and a bar he can tap that
 * downloads the new build and hands it to Android's installer. A check that fails changes nothing.
 */
public class UpdateBar {

    private final Activity a;
    private final DashView view;

    private volatile int state;          // 0 hidden, 1 newer, 2 downloading, 3 ready, 4 failed
    private volatile int pct;
    private volatile Update.Info info;
    private volatile File apk;
    private volatile boolean busy;
    private long lastCheck;

    public UpdateBar(Activity a, DashView view) {
        this.a = a;
        this.view = view;
    }

    /** one check when the app opens: at most every 30 minutes, only with a network, off the UI thread */
    public void checkOnOpen(final Runnable onWorker) {
        long now = System.currentTimeMillis();
        if (busy || state == 2 || now - lastCheck < 30 * 60 * 1000L) return;
        lastCheck = now;
        if (!Update.online(a)) return;
        onWorker.run();
    }

    /** runs on a worker thread */
    public void check() {
        try {
            final Update.Result r = Update.check(Perms.versionName(a), Perms.versionCode(a));
            if (r.state != Update.Result.NEWER || r.info == null) return;
            a.runOnUiThread(new Runnable() {
                @Override public void run() {
                    if (a.isFinishing()) return;
                    info = r.info;
                    state = 1;
                    apply();
                }
            });
        } catch (Throwable ignore) { }
    }

    public void apply() {
        Snap s = view.snap();
        s.updateBanner = state;
        s.updatePct = pct;
        view.setSnap(s);
    }

    /** the bar was tapped */
    public void tap() {
        if (state == 0 || busy) return;
        if (state == 3) {
            try {
                Update.install(a, apk);
            } catch (Throwable t) {
                Toast.makeText(a, "تعذّر فتح مثبّت أندرويد. جرّب تاني.", Toast.LENGTH_LONG).show();
            }
            return;
        }
        if (info == null) { state = 0; apply(); return; }
        if (!Perms.installOk(a)) {
            Perms.explain(a, "أندرويد مش بيسيب أي تطبيق ينزّل تحديث لنفسه. هتفتح الإعدادات، اختار «السماح من هذا المصدر»، وبعدين دوس على الشريط تاني.", new Runnable() {
                @Override public void run() {
                    try {
                        a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + a.getPackageName())));
                    } catch (Throwable t) {
                        Perms.openAppSettings(a);
                    }
                }
            });
            return;
        }
        download();
    }

    private void download() {
        final Update.Info i = info;
        busy = true;
        state = 2;
        pct = 0;
        apply();
        new Thread(new Runnable() {
            @Override public void run() {
                File dir = a.getCacheDir();
                File[] old = dir.listFiles();
                if (old != null) for (File f : old) if (f.getName().endsWith(".apk")) f.delete();
                String name = "deviceboard-" + (i.version.isEmpty() ? "update" : i.version) + ".apk";
                final File out = Update.download(i.url, new File(dir, name), i.sha256, new Update.Progress() {
                    @Override public void onProgress(final int p) {
                        a.runOnUiThread(new Runnable() {
                            @Override public void run() {
                                pct = p;
                                apply();
                            }
                        });
                    }
                });
                boolean ok = out != null;
                if (ok && i.sha256 != null && !i.sha256.isEmpty()) {
                    ok = i.sha256.equalsIgnoreCase(Update.sha256(out));
                }
                final boolean good = ok;
                a.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        busy = false;
                        if (!good) {
                            if (out != null) out.delete();
                            state = 4;
                        } else {
                            apk = out;
                            state = 3;
                        }
                        apply();
                    }
                });
            }
        }).start();
    }
}
