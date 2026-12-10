package com.mg4.baslangic.settings;

import android.content.Context;
import android.content.SharedPreferences;

/** Tuş başına kısa / uzun basma atamaları. */
public final class KeyStore {

    public static final class Binding {
        public final int action;
        public final String pkg;

        public Binding(int action, String pkg) {
            this.action = action;
            this.pkg = pkg == null ? "" : pkg;
        }
    }

    private static final Binding NONE = new Binding(Actions.NONE, "");

    private KeyStore() {
    }

    private static String actionKey(int code, boolean longPress) {
        return "key_" + code + (longPress ? "_long_action" : "_short_action");
    }

    private static String pkgKey(int code, boolean longPress) {
        return "key_" + code + (longPress ? "_long_pkg" : "_short_pkg");
    }

    public static Binding get(Context context, int code, boolean longPress) {
        SharedPreferences prefs = Prefs.get(context);
        String key = actionKey(code, longPress);
        if (!prefs.contains(key)) {
            // Fabrika varsayılanı: telefon / sağ yıldız tuşuna uzun basınca çekmece.
            if (code == Keycodes.STAR_RIGHT && longPress) {
                return new Binding(Actions.DRAWER, "");
            }
            return NONE;
        }
        int action = prefs.getInt(key, Actions.NONE);
        String pkg = pkgKeyValue(prefs, pkgKey(code, longPress));
        return new Binding(action, pkg);
    }

    public static void set(Context context, int code, boolean longPress, int action, String pkg) {
        Prefs.get(context).edit()
                .putInt(actionKey(code, longPress), action)
                .putString(pkgKey(code, longPress), pkg == null ? "" : pkg)
                .apply();
    }

    public static String describe(Context context, int code, boolean longPress) {
        Binding binding = get(context, code, longPress);
        return Actions.label(context, binding.action, binding.pkg);
    }

    private static String pkgKeyValue(SharedPreferences prefs, String key) {
        String value = prefs.getString(key, "");
        return value == null ? "" : value;
    }
}
