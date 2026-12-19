package com.ahmed.deviceboard;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.os.Bundle;
import android.widget.ScrollView;

import com.ahmed.deviceboard.draw.Detail;

/** One card's own screen. Opened from a card tap or from a widget gauge. */
public class DetailActivity extends Activity {

    private final java.util.concurrent.atomic.AtomicReference<DetailView> viewRef =
            new java.util.concurrent.atomic.AtomicReference<>();
    private String kindRef = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        final String kind = getIntent().getStringExtra("kind");
        kindRef = kind;
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF08080A);
        sv.setFillViewport(true);
        final DetailView view = new DetailView(this);
        view.setListener(new DetailView.Listener() {
            @Override public void onAction() { clean(); }
            @Override public void onApp(String pkg) { openAppInfo(pkg); }
        });
        sv.addView(view);
        setContentView(sv);
        viewRef.set(view);

        Detail first = new Detail();
        first.title = Details.title(kind);
        view.setDetail(first);

        new Thread(new Runnable() {
            @Override public void run() {
                final Detail d = Details.build(DetailActivity.this, kind);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (!isFinishing()) view.setDetail(d);
                    }
                });
            }
        }).start();
    }

    private void openAppInfo(String pkg) {
        if (pkg == null || pkg.isEmpty()) return;
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)));
        } catch (Throwable ignore) { }
    }

    /** clears this app's own cache and temp files only, then shows what was actually freed */
    private void clean() {
        new Thread(new Runnable() {
            @Override public void run() {
                java.io.File[] dirs = {getCacheDir(), getCodeCacheDir(), getExternalCacheDir()};
                long before = 0;
                for (java.io.File dir : dirs) {
                    if (dir == null) continue;
                    java.io.File[] files = dir.listFiles();
                    if (files == null) continue;
                    for (java.io.File f : files) before += size(f);
                }
                for (java.io.File dir : dirs) {
                    if (dir == null) continue;
                    java.io.File[] files = dir.listFiles();
                    if (files == null) continue;
                    for (java.io.File f : files) delete(f);
                }
                long after = 0;
                for (java.io.File dir : dirs) {
                    if (dir == null) continue;
                    java.io.File[] files = dir.listFiles();
                    if (files == null) continue;
                    for (java.io.File f : files) after += size(f);
                }
                final long got = Math.max(0, before - after);
                final DetailView v = viewRef.get();
                final com.ahmed.deviceboard.draw.Detail rebuilt = Details.build(DetailActivity.this, kindRef, got);
                runOnUiThread(new Runnable() {
                    @Override public void run() { if (v != null && !isFinishing()) v.setDetail(rebuilt); }
                });
            }
        }).start();
    }

    private static long size(java.io.File f) {
        try {
            if (f.isFile()) return f.length();
            long total = 0;
            java.io.File[] kids = f.listFiles();
            if (kids != null) for (java.io.File k : kids) total += size(k);
            return total;
        } catch (Throwable t) {
            return 0;
        }
    }

    private static void delete(java.io.File f) {
        try {
            if (f.isDirectory()) {
                java.io.File[] kids = f.listFiles();
                if (kids != null) for (java.io.File k : kids) delete(k);
            }
            f.delete();
        } catch (Throwable ignore) { }
    }
}
