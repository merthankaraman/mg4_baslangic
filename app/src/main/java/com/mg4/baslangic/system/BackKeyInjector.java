package com.mg4.baslangic.system;

import android.os.SystemClock;
import android.util.Log;
import android.view.InputEvent;
import android.view.KeyEvent;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Geri / home / recents gibi tuşları enjekte eder.
 *
 * <p>Sistem UID'li ve platform imzalı uygulama INJECT_EVENTS iznine sahip olduğu için
 * erişilebilirlik servisi gerekmez. Reflection başarısız olursa system uid ile
 * {@code input keyevent} komutuna düşer (DriveHub Dort ile aynı yöntem).</p>
 */
public final class BackKeyInjector {

    private static final String TAG = "MG4_BACK";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private BackKeyInjector() {
    }

    public static void sendKey(final int keyCode) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                if (!inject(keyCode)) {
                    shell(keyCode);
                }
            }
        });
    }

    private static boolean inject(int keyCode) {
        try {
            Class<?> managerClass = Class.forName("android.hardware.input.InputManager");
            Object manager = managerClass.getMethod("getInstance").invoke(null);
            if (manager == null) {
                return false;
            }
            long now = SystemClock.uptimeMillis();
            KeyEvent down = new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0);
            KeyEvent up = new KeyEvent(now, now + 30, KeyEvent.ACTION_UP, keyCode, 0);

            java.lang.reflect.Method inject = managerClass.getMethod(
                    "injectInputEvent", InputEvent.class, int.class);
            inject.setAccessible(true);
            Object downResult = inject.invoke(manager, down, 0);
            Object upResult = inject.invoke(manager, up, 0);
            return !Boolean.FALSE.equals(downResult) || !Boolean.FALSE.equals(upResult);
        } catch (Throwable t) {
            Log.w(TAG, "injectInputEvent başarısız: " + t);
            return false;
        }
    }

    private static void shell(int keyCode) {
        try {
            new ProcessBuilder("input", "keyevent", String.valueOf(keyCode))
                    .redirectErrorStream(true)
                    .start();
        } catch (Exception e) {
            Log.w(TAG, "input keyevent başarısız: " + e.getMessage());
        }
    }
}
