package com.mg4.baslangic.service;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.mg4.baslangic.settings.Actions;
import com.mg4.baslangic.settings.KeyStore;
import com.mg4.baslangic.settings.Prefs;

import java.util.HashMap;
import java.util.Map;

/**
 * SAIC hardkey broadcast'ini eylemlere çevirir.
 *
 * <p>Broadcast yalnızca dinlenir; hiçbir zaman {@code abortBroadcast()} çağrılmaz.
 * Böylece tuşun orijinal işlevi (KeyMapper Pro'daki "do not remap") korunur.</p>
 */
public final class HardkeyRouter {

    private static final String TAG = "MG4_KEYS";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static final Map<Integer, Runnable> PENDING = new HashMap<>();
    private static final Map<Integer, Long> LONG_FIRED_AT = new HashMap<>();

    private HardkeyRouter() {
    }

    public static void handle(final Context context, final int code,
                              boolean down, boolean longPress) {
        if (!Prefs.keyListenEnabled(context)) {
            return;
        }
        // Tuş öğrenme ekranı açıkken atanmış eylemler çalışmasın.
        if (Prefs.captureMode(context)) {
            return;
        }
        if (code <= 0) {
            return;
        }

        final Context app = context.getApplicationContext();

        if (down) {
            Runnable previous = PENDING.remove(code);
            if (previous != null) {
                MAIN.removeCallbacks(previous);
            }

            final KeyStore.Binding shortBinding = KeyStore.get(app, code, false);
            final KeyStore.Binding longBinding = KeyStore.get(app, code, true);

            if (longPress) {
                Long firedAt = LONG_FIRED_AT.get(code);
                if (firedAt != null && System.currentTimeMillis() - firedAt < 450L) {
                    return;
                }
                KeyStore.Binding binding = longBinding.action != Actions.NONE
                        ? longBinding : shortBinding;
                if (binding.action != Actions.NONE) {
                    LONG_FIRED_AT.put(code, System.currentTimeMillis());
                    Actions.execute(app, binding.action, binding.pkg);
                }
                return;
            }

            if (longBinding.action != Actions.NONE) {
                Runnable runnable = new Runnable() {
                    @Override
                    public void run() {
                        PENDING.remove(code);
                        LONG_FIRED_AT.put(code, System.currentTimeMillis());
                        Actions.execute(app, longBinding.action, longBinding.pkg);
                        Log.i(TAG, "uzun basma: " + code + " → " + longBinding.action);
                    }
                };
                PENDING.put(code, runnable);
                MAIN.postDelayed(runnable, Prefs.longPressMs(app));
            } else if (shortBinding.action != Actions.NONE) {
                Actions.execute(app, shortBinding.action, shortBinding.pkg);
                Log.i(TAG, "kısa basma: " + code + " → " + shortBinding.action);
            }
        } else {
            Runnable pending = PENDING.remove(code);
            if (pending != null) {
                MAIN.removeCallbacks(pending);
                KeyStore.Binding shortBinding = KeyStore.get(app, code, false);
                if (shortBinding.action != Actions.NONE) {
                    Actions.execute(app, shortBinding.action, shortBinding.pkg);
                    Log.i(TAG, "kısa basma: " + code + " → " + shortBinding.action);
                }
            }
        }
    }
}
