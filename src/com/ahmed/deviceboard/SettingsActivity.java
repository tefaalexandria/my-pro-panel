package com.ahmed.deviceboard;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.ScrollView;
import android.widget.Toast;

import java.io.File;

import com.ahmed.deviceboard.draw.Snap;

/** The screen behind the gear: alerts, the live widget, the permissions and the update row. */
public class SettingsActivity extends Activity implements SettingsView.Listener {

    private SettingsView view;
    private Prefs prefs;
    private volatile int updateState;
    private volatile String updateStatus = "";
    private boolean updateBusy;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF08080A);
        sv.setFillViewport(true);
        view = new SettingsView(this);
        view.setListener(this);
        sv.addView(view);
        setContentView(sv);
        refresh();
    }

    @Override protected void onResume() {
        super.onResume();
        LiveService.refreshOverlay();      // the grant may have been given while he was in the system screen
        refresh();
    }

    /**
     * The switches and permission states come straight from the phone, never from memory. Every read is
     * on its own, so one refusing on some ROM cannot blank the rest of the screen - and the update row
     * is set first, because it has to be there whatever else fails.
     */
    private void refresh() {
        Snap s = new Snap();
        s.updateEnabled = true;
        s.updateState = updateState;
        s.updateStatus = updateStatus;
        s.installedVersion = safeVersion();
        try { s.usageAccess = DataUsage.hasAccess(this); } catch (Throwable ignore) { }
        try { s.activityOk = Steps.hasPermission(this); } catch (Throwable ignore) { }
        try { s.notifOk = Alerts.canNotify(this); } catch (Throwable ignore) { }
        try { s.locOk = Where.allowed(this); } catch (Throwable ignore) { }
        try { s.installOk = Perms.installOk(this); } catch (Throwable ignore) { }
        try { s.battOk = Perms.battOk(this); } catch (Throwable ignore) { }
        try { s.alertData = prefs.alertData(); } catch (Throwable ignore) { }
        try { s.alertBatt = prefs.alertBatt(); } catch (Throwable ignore) { }
        try { s.alertStorage = prefs.alertStor(); } catch (Throwable ignore) { }
        try { s.liveWidget = prefs.liveWidget(); } catch (Throwable ignore) { }
        try { s.overlayOk = Perms.overlayOk(this); } catch (Throwable ignore) { }
        try { s.overlayOn = prefs.overlay() && s.overlayOk && prefs.liveWidget(); } catch (Throwable ignore) { }
        try { s.battAt = prefs.battThreshold(); } catch (Throwable ignore) { }
        try { s.refreshMin = prefs.refreshMin(); } catch (Throwable ignore) { }
        try { s.exactOk = Perms.exactOk(this); } catch (Throwable ignore) { }
        view.setSnap(s);
    }

    private String safeVersion() {
        try { return Perms.versionName(this); } catch (Throwable t) { return ""; }
    }

    @Override public void onBack() { finish(); }

    @Override public void onSwitch(int index, boolean on) {
        prefs.setAlert(index, on);
        if (index == 1) BatteryWatchService.sync(this);   // the battery alert watches from a service
        refresh();
    }

    /** «عن التطبيق» has its own screen now: logo, build, and how to reach him */
    @Override public void onAbout() {
        try { startActivity(new Intent(this, AboutActivity.class)); } catch (Throwable ignore) { }
    }

    /** one minute keeps the widget current; five minutes costs less battery */
    @Override public void onRefreshMin() {
        prefs.setRefreshMin(prefs.refreshMin() <= 1 ? 5 : 1);
        AlarmScheduler.schedule(this);
        refresh();
    }

    /** the battery alert level: 50 to 100, applied the moment he lets go of the slider */
    @Override public void onBattAt() {
        final android.widget.SeekBar bar = new android.widget.SeekBar(this);
        final android.widget.TextView value = new android.widget.TextView(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        value.setPadding(pad, pad, pad, 0);
        value.setTextSize(18);
        bar.setMax(BatteryChime.MAX - BatteryChime.MIN);
        bar.setProgress(prefs.battThreshold() - BatteryChime.MIN);
        value.setText("تنبيه عند " + prefs.battThreshold() + "%");
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.addView(value);
        box.addView(bar);
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar b, int progress, boolean fromUser) {
                value.setText("تنبيه عند " + (BatteryChime.MIN + progress) + "%");
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar b) { }
            @Override public void onStopTrackingTouch(android.widget.SeekBar b) { }
        });
        new android.app.AlertDialog.Builder(this)
                .setTitle("تنبيه البطارية")
                .setView(box)
                .setPositiveButton("تمام", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        prefs.setBattThreshold(BatteryChime.MIN + bar.getProgress());
                        BatteryWatchService.sync(SettingsActivity.this);
                        refresh();
                    }
                })
                .setNegativeButton("بعدين", null)
                .show();
    }

    @Override public void onLive(boolean on) {
        prefs.setLiveWidget(on);
        if (!on) prefs.setOverlay(false);      // the pill has nothing to sample once the live mode is off
        try {
            if (on) startForegroundService(new Intent(this, LiveService.class));
            else stopService(new Intent(this, LiveService.class));
        } catch (Throwable ignore) { }
        refresh();
    }

    /**
     * The pill needs the live sampler, so switching it on switches the live mode on with it. Without the
     * draw-over-other-apps grant it asks for exactly that grant, and the pill appears once it is given.
     */
    @Override public void onOverlay(boolean on) {
        prefs.setOverlay(on);
        if (on) {
            prefs.setLiveWidget(true);
            try { startForegroundService(new Intent(this, LiveService.class)); } catch (Throwable ignore) { }
            if (!Perms.overlayOk(this)) Perms.askOverlay(this);
        }
        LiveService.refreshOverlay();
        refresh();
    }

    @Override public void onPermission(int index) { Perms.ask(this, index); }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        refresh();
    }

    // ---- the update row

    @Override public void onUpdate() {
        if (updateBusy) return;
        if (!Update.configured()) {
            setUpdate(5, "التحديث مش متظبط في النسخة دي.");
            return;
        }
        updateBusy = true;
        setUpdate(1, "بجرب أتصل…");
        new Thread(new Runnable() {
            @Override public void run() {
                final Update.Result r = Update.check(Perms.versionName(SettingsActivity.this), Perms.versionCode(SettingsActivity.this));
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (r.state == Update.Result.NEWER) {
                            setUpdate(2, "فيه إصدار أحدث: " + r.info.version);
                            askInstallPermission(r.info);
                        } else if (r.state == Update.Result.LATEST) {
                            updateBusy = false;
                            setUpdate(6, "انت على آخر إصدار.");
                        } else {
                            updateBusy = false;
                            setUpdate(5, "مش قادر أتأكد من التحديث دلوقتي.");
                        }
                    }
                });
            }
        }).start();
    }

    private void askInstallPermission(final Update.Info info) {
        if (Perms.installOk(this)) { downloadUpdate(info); return; }
        updateBusy = false;
        Perms.explain(this, "أندرويد مش بيسيب أي تطبيق ينزّل تحديث لنفسه. هتفتح الإعدادات، اختار «السماح من هذا المصدر»، وبعدين اضغط «ابحث عن تحديث» تاني.", new Runnable() {
            @Override public void run() {
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:" + getPackageName())));
                } catch (Throwable t) {
                    Perms.openAppSettings(SettingsActivity.this);
                }
            }
        });
    }

    private void downloadUpdate(final Update.Info info) {
        updateBusy = true;
        setUpdate(3, "بنزّل التحديث… 0%");
        new Thread(new Runnable() {
            @Override public void run() {
                File dir = getCacheDir();
                File[] old = dir.listFiles();
                if (old != null) for (File f : old) if (f.getName().endsWith(".apk")) f.delete();
                String name = "deviceboard-" + (info.version.isEmpty() ? "update" : info.version) + ".apk";
                final File out = Update.download(info.url, new File(dir, name), info.sha256, new Update.Progress() {
                    @Override public void onProgress(final int pct) {
                        runOnUiThread(new Runnable() {
                            @Override public void run() { setUpdate(3, "بنزّل التحديث… " + pct + "%"); }
                        });
                    }
                });
                boolean ok = out != null;
                if (ok && info.sha256 != null && !info.sha256.isEmpty()) {
                    ok = info.sha256.equalsIgnoreCase(Update.sha256(out));
                }
                final boolean good = ok;
                final File apk = out;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        updateBusy = false;
                        if (!good) {
                            if (apk != null) apk.delete();
                            setUpdate(5, "مش قادر أنزّل التحديث دلوقتي. جرّب تاني بعدين.");
                            return;
                        }
                        setUpdate(4, "التنزيل خلص. هيفتح مثبّت أندرويد، اضغط «تثبيت».");
                        installApk(apk);
                    }
                });
            }
        }).start();
    }

    /** Hands the file to Android's own installer over this app's provider; he still taps install. */
    private void installApk(File f) {
        Uri uri = Uri.parse("content://" + getPackageName() + ".apk/" + f.getName());
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivity(i); }
        catch (Throwable t) { Toast.makeText(this, "تعذّر فتح مثبّت أندرويد. جرّب تاني.", Toast.LENGTH_LONG).show(); }
    }

    private void setUpdate(int state, String status) {
        updateState = state;
        updateStatus = status == null ? "" : status;
        Snap s = view.snap();
        s.updateState = updateState;
        s.updateStatus = updateStatus;
        s.installedVersion = safeVersion();
        s.updateEnabled = true;
        view.setSnap(s);
    }
}
