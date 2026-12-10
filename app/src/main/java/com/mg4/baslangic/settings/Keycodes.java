package com.mg4.baslangic.settings;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * MG4 EH32 direksiyon / donanım tuş kodları.
 *
 * <p>Kaynak: SAIC R69 EOL PhysicalKeysBroadcastReceiver ve
 * {@code com.saic.keyevent.hardkey.report} logcat kayıtları
 * (DriveHub Dort / DiAuto-MG4).</p>
 */
public final class Keycodes {

    public static final int HOME = 3;
    public static final int BACK = 4;
    public static final int STAR_LEFT = 17;
    public static final int STAR_RIGHT = 286;
    public static final int VOICE = 287;
    public static final int PHONE = 291;
    public static final int MEDIA_PLAY_PAUSE = 301;

    /** Ayarlar ekranında her zaman gösterilen tuşlar. */
    public static final int[] KNOWN = {
            17, 286, 18, 5, 16, 291, 287, 301,
            6, 7, 8, 9, 10, 23, 110, 164, 87, 88,
            3, 4, 24, 25, 66, 187
    };

    private static final Set<Integer> KNOWN_SET = new HashSet<>();

    static {
        for (int code : KNOWN) {
            KNOWN_SET.add(code);
        }
    }

    private Keycodes() {
    }

    public static boolean isKnown(int code) {
        return KNOWN_SET.contains(code);
    }

    public static String label(int code) {
        switch (code) {
            case 3:
                return "Ana ekran (Home)";
            case 4:
                return "Geri";
            case 5:
                return "Telefon (5)";
            case 6:
                return "Direksiyon yukarı";
            case 7:
                return "Direksiyon aşağı";
            case 8:
                return "Direksiyon OK";
            case 9:
                return "Direksiyon sol";
            case 10:
                return "Direksiyon sağ";
            case 16:
                return "Telefon (16)";
            case 17:
                return "Sol yıldız ★";
            case 18:
                return "Sağ yıldız ★ (alias)";
            case 19:
                return "Yukarı";
            case 20:
                return "Aşağı";
            case 21:
                return "Sol";
            case 22:
                return "Sağ";
            case 23:
                return "Merkez / OK";
            case 24:
                return "Ses +";
            case 25:
                return "Ses −";
            case 26:
                return "Güç";
            case 66:
                return "Direksiyon OK / Enter";
            case 83:
                return "Bildirim";
            case 84:
                return "Ara";
            case 85:
                return "Medya oynat / duraklat";
            case 86:
                return "Medya durdur";
            case 87:
                return "Sonraki parça";
            case 88:
                return "Önceki parça";
            case 91:
                return "Mikrofon kapat";
            case 110:
                return "Kaynak (Source)";
            case 126:
                return "Oynat";
            case 127:
                return "Duraklat";
            case 130:
                return "Medya kaydet";
            case 164:
                return "Sessiz (Mute)";
            case 187:
                return "Son kullanılanlar";
            case 286:
                return "Sağ yıldız ★ / Telefon";
            case 287:
                return "Sesli asistan";
            case 291:
                return "Telefon";
            case 301:
                return "Direksiyon medya (oynat / duraklat)";
            default:
                return "Bilinmeyen tuş";
        }
    }

    public static String codeLabel(int code) {
        return label(code) + " • " + code;
    }

    public static String knownList() {
        return Arrays.toString(KNOWN);
    }
}
