package com.mg4.baslangic.settings;

import android.app.ActivityOptions;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Toast;

import com.mg4.baslangic.MainActivity;
import com.mg4.baslangic.SettingsActivity;
import com.mg4.baslangic.system.BackKeyInjector;

/** Atanabilir eylemler ve çalıştırılmaları. */
public final class Actions {

    public static final int NONE = 0;
    public static final int DRAWER = 1;
    public static final int OPEN_APP = 2;
    public static final int BACK = 3;
    public static final int HOME = 4;
    public static final int RECENTS = 5;
    public static final int NOTIFICATIONS = 6;
    public static final int SETTINGS = 7;

    public static final int[] ALL = {
            NONE, DRAWER, OPEN_APP, BACK, HOME, RECENTS, NOTIFICATIONS, SETTINGS
    };

    private Actions() {
    }

    public static String label(Context context, int action, String pkg) {
        switch (action) {
            case DRAWER:
                return "Uygulama çekmecesi";
            case OPEN_APP:
                return "Uygulama: " + appLabel(context, pkg);
            case BACK:
                return "Geri";
            case HOME:
                return "Ana ekran";
            case RECENTS:
                return "Son kullanılanlar";
            case NOTIFICATIONS:
                return "Bildirimler";
            case SETTINGS:
                return "MG4 Başlangıç ayarları";
            case NONE:
            default:
                return "Atanmadı";
        }
    }

    public static String[] labels(Context context, String pkg) {
        String[] labels = new String[ALL.length];
        for (int i = 0; i < ALL.length; i++) {
            labels[i] = label(context, ALL[i], pkg);
        }
        return labels;
    }

    public static String appLabel(Context context, String pkg) {
        if (pkg == null || pkg.isEmpty()) {
            return "seçilmedi";
        }
        try {
            PackageManager pm = context.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    public static void execute(Context context, int action, String pkg) {
        Context app = context.getApplicationContext();
        switch (action) {
            case DRAWER:
                openDrawer(app);
                break;
            case OPEN_APP:
                openApp(app, pkg);
                break;
            case BACK:
                BackKeyInjector.sendKey(android.view.KeyEvent.KEYCODE_BACK);
                break;
            case HOME:
                openHome(app);
                break;
            case RECENTS:
                BackKeyInjector.sendKey(android.view.KeyEvent.KEYCODE_APP_SWITCH);
                break;
            case NOTIFICATIONS:
                expandNotifications(app);
                break;
            case SETTINGS:
                openSettings(app);
                break;
            case NONE:
            default:
                break;
        }
    }

    public static void openDrawer(Context context) {
        try {
            Intent intent = new Intent(context, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            intent.putExtra("open_drawer", true);
            startFullscreen(context, intent);
        } catch (Exception e) {
            toast(context, "Uygulama çekmecesi açılamadı: " + e.getMessage());
        }
    }

    public static void openApp(Context context, String pkg) {
        if (pkg == null || pkg.isEmpty()) {
            toast(context, "Önce bir uygulama seçin.");
            return;
        }
        try {
            PackageManager pm = context.getPackageManager();
            Intent intent = pm.getLaunchIntentForPackage(pkg);
            if (intent == null) {
                toast(context, "Uygulama bulunamadı: " + pkg);
                return;
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            context.startActivity(intent);
        } catch (Exception e) {
            toast(context, "Uygulama açılamadı: " + e.getMessage());
        }
    }

    public static void openHome(Context context) {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_HOME);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            BackKeyInjector.sendKey(android.view.KeyEvent.KEYCODE_HOME);
        }
    }

    public static void openSettings(Context context) {
        try {
            Intent intent = new Intent(context, SettingsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startFullscreen(context, intent);
        } catch (Exception e) {
            toast(context, "Ayarlar açılamadı: " + e.getMessage());
        }
    }

    /**
     * AVD'nin desktop/freeform modunda Activity'nin küçük pencerede açılmasını engeller.
     * Araçta zaten tam ekran olduğu için davranış değişmez.
     */
    private static void startFullscreen(Context context, Intent intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                ActivityOptions options = ActivityOptions.makeBasic();
                // ActivityOptions.setLaunchWindowingMode gizli API; reflection ile çağrılır.
                // WindowConfiguration.WINDOWING_MODE_FULLSCREEN = 1
                java.lang.reflect.Method setMode = ActivityOptions.class.getMethod(
                        "setLaunchWindowingMode", int.class);
                setMode.invoke(options, 1);
                context.startActivity(intent, options.toBundle());
                return;
            } catch (Throwable ignored) {
            }
        }
        context.startActivity(intent);
    }

    @SuppressLint("WrongConstant")
    private static void expandNotifications(Context context) {
        try {
            Object service = context.getSystemService("statusbar");
            if (service != null) {
                service.getClass().getMethod("expandNotificationsPanel").invoke(service);
                return;
            }
        } catch (Throwable ignored) {
        }
        BackKeyInjector.sendKey(android.view.KeyEvent.KEYCODE_NOTIFICATION);
    }

    private static void toast(Context context, String text) {
        try {
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {
        }
    }
}
