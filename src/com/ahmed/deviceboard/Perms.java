package com.ahmed.deviceboard;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

/** Everything this app needs from the system: one short line first, then that permission's own screen. */
public class Perms {

    public static boolean installOk(Context c) {
        return Build.VERSION.SDK_INT < 26 || c.getPackageManager().canRequestPackageInstalls();
    }

    public static boolean battOk(Context c) {
        try {
            android.os.PowerManager pm = (android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean exactOk(Context c) {
        try {
            if (Build.VERSION.SDK_INT < 31) return true;
            android.app.AlarmManager am = (android.app.AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            return am != null && am.canScheduleExactAlarms();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean overlayOk(Context c) {
        try { return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c); }
        catch (Throwable t) { return false; }
    }

    public static String versionName(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (Throwable t) { return ""; }
    }

    public static int versionCode(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode; }
        catch (Throwable t) { return 0; }
    }

    /** one pass through everything the app needs, each with one short line, never asked twice */
    public static void next(Activity a, Prefs prefs) {
        if (Build.VERSION.SDK_INT >= 23 && !Where.allowed(a) && !prefs.asked("location")) { once(a, prefs, "location", 3); return; }
        if (!prefs.asked("usage")) { once(a, prefs, "usage", 0); return; }
        if (!prefs.asked("activity") && !Steps.hasPermission(a)) { once(a, prefs, "activity", 1); return; }
        if (!prefs.asked("notif") && !Alerts.canNotify(a)) { once(a, prefs, "notif", 2); return; }
        if (!prefs.asked("install") && !installOk(a)) { once(a, prefs, "install", 4); return; }
        if (!prefs.asked("battery") && !battOk(a)) { once(a, prefs, "battery", 5); return; }
        if (!prefs.asked("overlay") && !overlayOk(a)) { once(a, prefs, "overlay", 7); return; }
        if (!prefs.asked("exact") && !exactOk(a)) { once(a, prefs, "exact", 8); return; }
    }

    private static void once(Activity a, Prefs prefs, String what, int index) {
        prefs.setAsked(what);
        ask(a, index);
    }

    public static void ask(Activity a, int index) {
        switch (index) {
            case 0: askUsage(a); break;
            case 1: askActivity(a); break;
            case 2: askNotif(a); break;
            case 3: askLocation(a); break;
            case 4: askInstall(a); break;
            case 5: askBattery(a); break;
            case 7: askOverlay(a); break;
            case 8: askExact(a); break;
            default: askAutostart(a); break;
        }
    }

    static void explain(Activity a, String line, final Runnable ok) {
        new AlertDialog.Builder(a)
                .setMessage(line)
                .setPositiveButton("تمام", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { ok.run(); }
                })
                .setNegativeButton("بعدين", null)
                .show();
    }

    private static void askUsage(final Activity a) {
        explain(a, "محتاج إذن الوصول للاستخدام عشان أعرف كل تطبيق سحب نت قد إيه.", new Runnable() {
            @Override public void run() {
                try {
                    a.startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
                } catch (Exception e) {
                    openAppSettings(a);
                }
            }
        });
    }

    private static void askActivity(final Activity a) {
        explain(a, "محتاج إذن النشاط البدني عشان أعد خطواتك من حساس الموبايل.", new Runnable() {
            @Override public void run() {
                if (Build.VERSION.SDK_INT >= 29) {
                    a.requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION}, 8);
                } else {
                    openAppSettings(a);
                }
            }
        });
    }

    private static void askNotif(final Activity a) {
        explain(a, "محتاج إذن الإشعارات عشان أقدر أنبهك على الاستهلاك والبطارية.", new Runnable() {
            @Override public void run() {
                if (Build.VERSION.SDK_INT >= 33) {
                    a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
                } else {
                    openAppSettings(a);
                }
            }
        });
    }

    private static void askLocation(final Activity a) {
        explain(a, "محتاج موقعك عشان الطقس يبقى لمكانك انت، مش مكان ثابت. التقريب كفاية.", new Runnable() {
            @Override public void run() {
                if (Build.VERSION.SDK_INT >= 23) {
                    a.requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, 9);
                } else {
                    openAppSettings(a);
                }
            }
        });
    }

    private static void askInstall(final Activity a) {
        explain(a, "أندرويد مش بيسيب أي تطبيق ينزّل تحديث لنفسه. هتفتح الإعدادات، اختار «السماح من هذا المصدر».", new Runnable() {
            @Override public void run() {
                try {
                    a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:" + a.getPackageName())));
                } catch (Throwable t) {
                    openAppSettings(a);
                }
            }
        });
    }

    private static void askBattery(final Activity a) {
        explain(a, "من غير استثناء البطارية، HyperOS بيقفل تحديث الودجت الحي وهو في جيبك.", new Runnable() {
            @Override public void run() {
                try {
                    a.startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:" + a.getPackageName())));
                } catch (Throwable t) {
                    try {
                        a.startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                    } catch (Throwable ignore) {
                        openAppSettings(a);
                    }
                }
            }
        });
    }

    static void askExact(final Activity a) {
        explain(a, "محتاج إذن التنبيهات الدقيقة عشان الودجت يتحدّث في معاده بدل ما يستنى ربع ساعة.", new Runnable() {
            @Override public void run() {
                try {
                    a.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:" + a.getPackageName())));
                } catch (Throwable t) {
                    openAppSettings(a);
                }
            }
        });
    }

    static void askOverlay(final Activity a) {
        explain(a, "محتاج إذن الرسم فوق التطبيقات عشان السرعة تفضل ظاهرة وانت في أي تطبيق تاني.", new Runnable() {
            @Override public void run() {
                try {
                    a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + a.getPackageName())));
                } catch (Throwable t) {
                    openAppSettings(a);
                }
            }
        });
    }

    private static void askAutostart(final Activity a) {
        explain(a, "التشغيل التلقائي في HyperOS بيسيب الودجت يتحدث وهو مقفول.", new Runnable() {
            @Override public void run() {
                try {
                    Intent i = new Intent();
                    i.setComponent(new ComponentName("com.miui.securitycenter",
                            "com.miui.permcenter.autostart.AutoStartManagementActivity"));
                    a.startActivity(i);
                } catch (Exception e) {
                    try {
                        Intent i = new Intent("miui.intent.action.APP_PERM_EDITOR");
                        i.setComponent(new ComponentName("com.miui.securitycenter",
                                "com.miui.permcenter.permissions.PermissionsEditorActivity"));
                        i.putExtra("extra_pkgname", a.getPackageName());
                        a.startActivity(i);
                    } catch (Exception e2) {
                        openAppSettings(a);
                    }
                }
            }
        });
    }

    public static void openAppSettings(Activity a) {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + a.getPackageName()));
            a.startActivity(i);
        } catch (Exception ignore) { }
    }
}
