package com.mg4.baslangic.system;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Process;
import android.provider.Settings;
import android.util.Log;

/** SYSTEM_ALERT_WINDOW iznini sistem UID'siyle otomatik vermeye çalışır. */
public final class OverlayPermission {

    private static final String TAG = "MG4_OVERLAY";

    /** AppOpsManager.OP_SYSTEM_ALERT_WINDOW */
    private static final int OP_SYSTEM_ALERT_WINDOW = 24;

    private OverlayPermission() {
    }

    public static boolean canDraw(Context context) {
        try {
            return Settings.canDrawOverlays(context);
        } catch (Exception e) {
            return false;
        }
    }

    /** AppOps üzerinden izni doğrudan açar; sistem UID'si gerekir. */
    public static boolean grantViaAppOps(Context context) {
        try {
            AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
            if (appOps == null) {
                return false;
            }
            java.lang.reflect.Method setMode = AppOpsManager.class.getMethod(
                    "setMode", int.class, int.class, String.class, int.class);
            setMode.setAccessible(true);
            setMode.invoke(appOps, OP_SYSTEM_ALERT_WINDOW, Process.myUid(),
                    context.getPackageName(), AppOpsManager.MODE_ALLOWED);
            return canDraw(context);
        } catch (Throwable t) {
            Log.w(TAG, "AppOps ile overlay izni verilemedi: " + t);
            return false;
        }
    }

    /** İzin yoksa önce AppOps dener, olmazsa false döner. */
    public static boolean ensure(Context context) {
        if (canDraw(context)) {
            return true;
        }
        return grantViaAppOps(context);
    }

    public static void openSettings(Context context) {
        try {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + context.getPackageName()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            try {
                Intent fallback = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(fallback);
            } catch (Exception ignored) {
            }
        }
    }
}
