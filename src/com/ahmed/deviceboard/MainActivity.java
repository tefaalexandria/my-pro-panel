package com.ahmed.deviceboard;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.widget.ScrollView;
import android.widget.Toast;

import java.io.File;

import com.ahmed.deviceboard.draw.Snap;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity implements DashView.Listener {

    private DashView view;
    private ScrollView scroll;
    private final Handler handler = new Handler();
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private Collector collector;
    private Prefs prefs;
    private volatile boolean running;
    private volatile int tab = 0;
    private volatile boolean forceApps;
    private List<Snap.AppUse> apps = new ArrayList<>();
    private long appsTs;
    private volatile int updateState;
    private volatile String updateStatus = "";
    private boolean updateBusy;
    private volatile boolean pendingData;
    private boolean firstPassDone;
    private UpdateBar updateBar;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        collector = new Collector(this);
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF08080A);
        scroll.setFillViewport(true);
        view = new DashView(this);
        view.setViewport(panelHeight());
        view.setListener(this);
        scroll.addView(view);
        setContentView(scroll);
        if (!prefs.raw().getBoolean("intro", false)) {
            prefs.raw().edit().putBoolean("intro", true).apply();
        }
        handler.postDelayed(new Runnable() {
            @Override public void run() { Perms.next(MainActivity.this, prefs); }
        }, 600);
        // the live widget is on from the first run; the switch turns it off
        if (!prefs.liveInit()) {
            prefs.setLiveInit();
            prefs.setLiveWidget(true);
        }
        handleCard(getIntent() == null ? null : getIntent().getStringExtra("card"));
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleCard(intent == null ? null : intent.getStringExtra("card"));
    }

    @Override protected void onResume() {
        super.onResume();
        running = true;
        forceApps = true;
        if (!firstPassDone) {
            firstPassDone = true;
            handler.postDelayed(new Runnable() {
                @Override public void run() { Perms.next(MainActivity.this, prefs); }
            }, 800);
        }
        handler.removeCallbacks(tick);
        handler.post(tick);
        handler.removeCallbacks(speedTick);
        handler.postDelayed(speedTick, 1000);
        if (prefs.liveWidget() && !LiveService.running) {
            try { startForegroundService(new Intent(this, LiveService.class)); } catch (Throwable ignore) { }
        }
        LiveService.refreshOverlay();
        BatteryWatchService.sync(this);
        if (updateBar == null) updateBar = new UpdateBar(this, view);
        updateBar.checkOnOpen(new Runnable() {
            @Override public void run() { exec.execute(new Runnable() {
                @Override public void run() { updateBar.check(); }
            }); }
        });
    }

    /** one-second network speed while the screen is in front */
    private volatile long widgetTs;

    private final Runnable speedTick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            exec.execute(new Runnable() {
                @Override public void run() {
                    final Snap s = view.snap();
                    collector.speed(s);
                    runOnUiThread(new Runnable() {
                        @Override public void run() { if (!isFinishing()) view.postInvalidate(); }
                    });
                }
            });
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onPause() {
        super.onPause();
        running = false;
        handler.removeCallbacks(tick);
        handler.removeCallbacks(speedTick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            exec.execute(new Runnable() {
                @Override public void run() {
                    try {
                        if (Weather.stale(prefs)) Weather.refresh(MainActivity.this);
                        final Snap s = collector.collect(250);
                        long now = System.currentTimeMillis();
                        if (forceApps || now - appsTs > 60000 || apps.isEmpty()) {
                            long from = tab == 0 ? DataUsage.startOfToday() : DataUsage.startOfMonth();
                            apps = DataUsage.perApp(MainActivity.this, from, now, 30);
                            appsTs = now;
                            forceApps = false;
                        }
                        s.apps = apps;
                        s.tab = tab;
                        s.updateState = updateState;
                        s.updateStatus = updateStatus;
                        // the widget is looked at even while the app is open: keep it current too
                        long t = System.currentTimeMillis();
                        if (t - widgetTs > 15000) {
                            widgetTs = t;
                            try { WidgetPusher.push(MainActivity.this, s); } catch (Throwable ignore) { }
                        }
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                if (isFinishing()) return;
                                view.setSnap(s);
                                if (pendingData) {
                                    pendingData = false;
                                    scroll.post(new Runnable() {
                                        @Override public void run() {
                                            float top = view.dataTop();
                                            if (top > 0) scroll.smoothScrollTo(0, (int) top);
                                        }
                                    });
                                }
                            }
                        });
                    } catch (Throwable ignore) {
                    }
                }
            });
            handler.postDelayed(this, 1500);
        }
    };

    @Override public void onTab(int t) {
        if (tab == t) return;
        tab = t;
        forceApps = true;
        Snap s = view.snap();
        s.tab = t;
        view.setSnap(s);
    }

    private void handleCard(String card) {
        if (card == null) return;
        if ("net".equals(card)) { pendingData = true; return; }
        if ("clock".equals(card)) return;
        openDetail(card);
    }

    private void openDetail(String kind) {
        try {
            Intent i = new Intent(this, DetailActivity.class);
            i.putExtra("kind", kind);
            startActivity(i);
        } catch (Throwable ignore) { }
    }

    @Override public void onBanner() {
        if (updateBar == null) updateBar = new UpdateBar(this, view);
        updateBar.tap();
    }

    @Override public void onCard(int index) {
        switch (index) {
            case 0: openDetail("cpu"); break;
            case 1: openDetail("ram"); break;
            case 2: openDetail("stor"); break;
            case 3: openDetail("batt"); break;
            case 4:
                pendingData = true;
                float top = view.dataTop();
                if (top > 0) { scroll.smoothScrollTo(0, (int) top); pendingData = false; }
                break;
            case 5:
                if (!view.snap().activityOk) Perms.ask(this, 1);
                else openDetail("steps");
                break;
            default:
                if (!view.snap().locOk) Perms.ask(this, 3);
                else openDetail("weather");
                break;
        }
    }

    /** the App info screen, where Force stop is one tap away */
    private void openAppInfo(String pkg) {
        if (pkg == null || pkg.isEmpty()) return;
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)));
        } catch (Throwable t) {
            try { startActivity(new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)); } catch (Throwable ignore) { }
        }
    }

    @Override public void onAppRow(int index) {
        if (index >= 0 && index < apps.size()) openAppInfo(apps.get(index).pkg);
    }

    @Override public void onAppChip(int index) {
        if (index >= 0 && index < apps.size()) openAppInfo(apps.get(index).pkg);
    }

    @Override public void onCleaner() {
        String comp = view.snap().memCleaner;
        if (comp == null || !comp.contains("/")) return;
        String[] p = comp.split("/");
        try {
            startActivity(new Intent().setComponent(new ComponentName(p[0], p[1])));
        } catch (Throwable ignore) { }
    }

    /** the gear opens this app's own settings screen, never a system one */
    @Override public void onGear() {
        try { startActivity(new Intent(this, SettingsActivity.class)); }
        catch (Throwable ignore) { }
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        handler.postDelayed(new Runnable() {
            @Override public void run() { Perms.next(MainActivity.this, prefs); }
        }, 400);
    }

    /** the panel the grid has to fill: the window minus the system bars */
    private float panelHeight() {
        try {
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            int h = dm.heightPixels;
            int status = dimen("status_bar_height");
            int nav = dimen("navigation_bar_height");
            return Math.max(h * 0.6f, h - status - nav);
        } catch (Throwable t) {
            return getResources().getDisplayMetrics().heightPixels * 0.94f;
        }
    }

    private int dimen(String name) {
        try {
            int id = getResources().getIdentifier(name, "dimen", "android");
            return id > 0 ? getResources().getDimensionPixelSize(id) : 0;
        } catch (Throwable t) { return 0; }
    }
}
