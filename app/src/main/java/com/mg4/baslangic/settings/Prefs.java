package com.mg4.baslangic.settings;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/** Uygulama tercihleri. Tüm ayarlar tek bir SharedPreferences dosyasında tutulur. */
public final class Prefs {

    private static final String FILE = "mg4_baslangic";

    private static final String K_GESTURES = "gestures_enabled";
    private static final String K_SWAP = "swap_sides";
    private static final String K_SWIPE_HEIGHT = "swipe_height_dp";
    private static final String K_RIGHT_ACTION = "right_action";
    private static final String K_RIGHT_PACKAGE = "right_package";
    private static final String K_KEY_LISTEN = "key_listen_enabled";
    private static final String K_LONG_MS = "long_press_ms";
    private static final String K_LAST_CODE = "last_key_code";
    private static final String K_LAST_LONG = "last_key_long";
    private static final String K_LAST_TIME = "last_key_time";
    private static final String K_LAST_SOURCE = "last_key_source";
    private static final String K_LEARNED = "learned_keys";
    private static final String K_CAPTURE = "key_capture_mode";
    private static final String K_ONBOARDING_DONE = "onboarding_done";

    private Prefs() {
    }

    public static SharedPreferences get(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static boolean gesturesEnabled(Context context) {
        return get(context).getBoolean(K_GESTURES, true);
    }

    public static void setGesturesEnabled(Context context, boolean value) {
        get(context).edit().putBoolean(K_GESTURES, value).apply();
    }

    public static boolean swapSides(Context context) {
        return get(context).getBoolean(K_SWAP, false);
    }

    public static void setSwapSides(Context context, boolean value) {
        get(context).edit().putBoolean(K_SWAP, value).apply();
    }

    public static int swipeHeightDp(Context context) {
        return get(context).getInt(K_SWIPE_HEIGHT, 20);
    }

    public static void setSwipeHeightDp(Context context, int value) {
        get(context).edit().putInt(K_SWIPE_HEIGHT, value).apply();
    }

    public static int rightAction(Context context) {
        return get(context).getInt(K_RIGHT_ACTION, Actions.DRAWER);
    }

    public static void setRightAction(Context context, int action) {
        get(context).edit().putInt(K_RIGHT_ACTION, action).apply();
    }

    public static String rightPackage(Context context) {
        return get(context).getString(K_RIGHT_PACKAGE, "");
    }

    public static void setRightPackage(Context context, String pkg) {
        get(context).edit().putString(K_RIGHT_PACKAGE, pkg == null ? "" : pkg).apply();
    }

    public static boolean keyListenEnabled(Context context) {
        return get(context).getBoolean(K_KEY_LISTEN, true);
    }

    public static void setKeyListenEnabled(Context context, boolean value) {
        get(context).edit().putBoolean(K_KEY_LISTEN, value).apply();
    }

    public static int longPressMs(Context context) {
        return get(context).getInt(K_LONG_MS, 650);
    }

    public static void setLongPressMs(Context context, int value) {
        get(context).edit().putInt(K_LONG_MS, value).apply();
    }

    public static boolean captureMode(Context context) {
        return get(context).getBoolean(K_CAPTURE, false);
    }

    public static void setCaptureMode(Context context, boolean value) {
        get(context).edit().putBoolean(K_CAPTURE, value).apply();
    }

    public static boolean onboardingDone(Context context) {
        return get(context).getBoolean(K_ONBOARDING_DONE, false);
    }

    public static void setOnboardingDone(Context context, boolean value) {
        get(context).edit().putBoolean(K_ONBOARDING_DONE, value).apply();
    }

    public static void recordLastKey(Context context, int code, boolean longPress, String source) {
        get(context).edit()
                .putInt(K_LAST_CODE, code)
                .putBoolean(K_LAST_LONG, longPress)
                .putLong(K_LAST_TIME, System.currentTimeMillis())
                .putString(K_LAST_SOURCE, source == null ? "" : source)
                .apply();
        addLearnedKey(context, code);
    }

    public static int lastKeyCode(Context context) {
        return get(context).getInt(K_LAST_CODE, -1);
    }

    public static boolean lastKeyLong(Context context) {
        return get(context).getBoolean(K_LAST_LONG, false);
    }

    public static long lastKeyTime(Context context) {
        return get(context).getLong(K_LAST_TIME, 0L);
    }

    public static Set<Integer> learnedKeys(Context context) {
        Set<String> raw = get(context).getStringSet(K_LEARNED, null);
        Set<Integer> out = new HashSet<>();
        if (raw != null) {
            for (String s : raw) {
                try {
                    out.add(Integer.parseInt(s));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return out;
    }

    private static void addLearnedKey(Context context, int code) {
        if (code < 0) {
            return;
        }
        SharedPreferences prefs = get(context);
        Set<String> raw = prefs.getStringSet(K_LEARNED, null);
        Set<String> copy = raw == null ? new HashSet<String>() : new HashSet<>(raw);
        if (copy.add(String.valueOf(code))) {
            prefs.edit().putStringSet(K_LEARNED, copy).apply();
        }
    }

    public static void clearLearnedKeys(Context context) {
        get(context).edit().remove(K_LEARNED).apply();
    }

    public static void reset(Context context) {
        get(context).edit().clear().apply();
    }
}
