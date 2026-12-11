package com.mg4.baslangic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.mg4.baslangic.service.EdgeSwipeService;
import com.mg4.baslangic.settings.Actions;
import com.mg4.baslangic.settings.KeyStore;
import com.mg4.baslangic.settings.Keycodes;
import com.mg4.baslangic.settings.Prefs;
import com.mg4.baslangic.system.BackKeyInjector;
import com.mg4.baslangic.system.OverlayPermission;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Tüm ayarlar tek ekranda; XML yerine programatik olarak kurulur. */
public class SettingsActivity extends Activity {

    private static final int REQ_RIGHT_APP = 101;
    private static final int REQ_KEY_APP = 102;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private LinearLayout content;
    private TextView lastKeyValue;

    private int pendingKeyCode = -1;
    private boolean pendingLongPress = false;

    private AlertDialog captureDialog;
    private BroadcastReceiver captureReceiver;
    private boolean captureArmed;
    private int capturePressedCode = -1;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updateLastKey();
            handler.postDelayed(this, 500L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundResource(R.drawable.bg_main);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(44), dp(22), dp(44), dp(28));
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        // Önceki oturumdan yarım kalmış tuş öğrenme modu varsa temizle.
        Prefs.setCaptureMode(this, false);

        rebuild();
    }

    @Override
    protected void onResume() {
        super.onResume();
        rebuild();
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        if (captureArmed) {
            cancelKeyCapture();
        }
        handler.removeCallbacks(ticker);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        cancelKeyCapture();
        super.onDestroy();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (captureArmed) {
            int code = event.getKeyCode();
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                capturePressedCode = code;
                if (event.getRepeatCount() > 0 || event.isLongPress()) {
                    finishKeyCapture(code, true);
                    return super.dispatchKeyEvent(event);
                }
            } else if (event.getAction() == KeyEvent.ACTION_UP && capturePressedCode == code) {
                finishKeyCapture(code, false);
            }
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            Prefs.recordLastKey(this, event.getKeyCode(), false, "settings");
        }
        return super.dispatchKeyEvent(event);
    }

    // ---------------------------------------------------------------------
    // Ekranın kurulması
    // ---------------------------------------------------------------------

    private void rebuild() {
        content.removeAllViews();
        buildHeader();
        buildSwipeSection();
        buildKeySection();
        buildSystemSection();
        buildFooter();
    }

    private void buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);

        TextView title = text("Ayarlar", 34f, R.color.text_primary);
        title.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        titles.addView(title);

        TextView subtitle = text("MG4 Başlangıç  •  sürüm " + BuildConfig.VERSION_NAME,
                13f, R.color.text_secondary);
        subtitle.setPadding(0, dp(2), 0, 0);
        titles.addView(subtitle);

        header.addView(titles, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView close = pill("Kapat");
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        header.addView(close);

        content.addView(header, matchWrap());
    }

    private void buildSwipeSection() {
        addSectionTitle("KAYDIRMA HAREKETLERİ");
        LinearLayout card = card();

        addSwitchRow(card, "Kenar kaydırmaları",
                "Sol alt köşeden yukarı: geri  •  sağ alt köşeden yukarı: seçili hedef",
                Prefs.gesturesEnabled(this), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        Prefs.setGesturesEnabled(SettingsActivity.this, isChecked);
                        EdgeSwipeService.reload(SettingsActivity.this);
                    }
                });

        addSwitchRow(card, "Sol / sağ yer değiştir",
                "Geri ve hedef eyleminin köşelerini takas eder",
                Prefs.swapSides(this), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        Prefs.setSwapSides(SettingsActivity.this, isChecked);
                        EdgeSwipeService.reload(SettingsActivity.this);
                    }
                });

        addClickRow(card, "Sağ kaydırma hedefi", rightTargetSummary(),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseRightTarget();
                    }
                });

        addClickRow(card, "Kaydırma alanı yüksekliği",
                Prefs.swipeHeightDp(this) + " dp", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseSwipeHeight();
                    }
                });

        addClickRow(card, "Geri tuşunu test et",
                "Dokununca sistem geri tuşu gönderilir", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        BackKeyInjector.sendKey(KeyEvent.KEYCODE_BACK);
                        toast("Geri tuşu gönderildi");
                    }
                });
    }

    private void buildKeySection() {
        addSectionTitle("DİREKSİYON / DONANIM TUŞLARI");
        LinearLayout card = card();

        addSwitchRow(card, "Tuş dinleme",
                "Tuşların orijinal işlevi korunur (KeyMapper Pro: do not remap)",
                Prefs.keyListenEnabled(this), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        Prefs.setKeyListenEnabled(SettingsActivity.this, isChecked);
                    }
                });

        addClickRow(card, "Yeni tuş öğren",
                "KeyMapper gibi: tuşa bas → kodu yakala → kısa/uzun atama ekranı",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startKeyCapture();
                    }
                });

        addClickRow(card, "Uzun basma süresi",
                Prefs.longPressMs(this) + " ms", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseLongPress();
                    }
                });

        addDivider(card);
        LinearLayout liveRow = new LinearLayout(this);
        liveRow.setOrientation(LinearLayout.HORIZONTAL);
        liveRow.setGravity(Gravity.CENTER_VERTICAL);
        liveRow.setPadding(0, dp(14), 0, dp(14));

        LinearLayout liveTexts = new LinearLayout(this);
        liveTexts.setOrientation(LinearLayout.VERTICAL);
        liveTexts.addView(text("Son algılanan tuş", 16f, R.color.text_primary));
        liveTexts.addView(text("Öğrenmek için direksiyondaki tuşa basın", 12f,
                R.color.text_secondary));
        liveRow.addView(liveTexts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        lastKeyValue = text("—", 14f, R.color.accent);
        lastKeyValue.setGravity(Gravity.END);
        liveRow.addView(lastKeyValue);
        card.addView(liveRow, matchWrap());

        for (final int code : keyCodes()) {
            String shortLabel = KeyStore.describe(this, code, false);
            String longLabel = KeyStore.describe(this, code, true);
            addClickRow(card, Keycodes.label(code) + "   ·   " + code,
                    "Kısa: " + shortLabel + "\nUzun: " + longLabel,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            choosePressType(code);
                        }
                    });
        }

        TextView note = text(
                "286, KeyMapper Pro'nun \"unknown key 286\" dediği tuştur. "
                        + "Bu ekran tuşları yalnızca dinler; arama, ses, medya gibi "
                        + "orijinal işlevler aynen çalışmaya devam eder.",
                12f, R.color.text_muted);
        note.setPadding(dp(2), dp(14), dp(2), dp(4));
        content.addView(note, matchWrap());

        LinearLayout tools = card();
        addClickRow(tools, "Öğrenilen tuşları temizle",
                "Listeyi varsayılan MG4 tuşlarına döndürür", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Prefs.clearLearnedKeys(SettingsActivity.this);
                        rebuild();
                    }
                });
    }

    private void buildSystemSection() {
        addSectionTitle("SİSTEM");
        LinearLayout card = card();

        boolean systemUid = Process.myUid() == 1000;
        addStatusRow(card, "Sistem UID (android.uid.system)",
                systemUid ? "Evet" : "Hayır (uid " + Process.myUid() + ")",
                systemUid, null, null);

        final boolean overlay = OverlayPermission.canDraw(this);
        addStatusRow(card, "Ekran üstü izni",
                overlay ? "Var" : "Yok", overlay,
                overlay ? null : "İzin ver", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!OverlayPermission.ensure(SettingsActivity.this)) {
                            OverlayPermission.openSettings(SettingsActivity.this);
                        } else {
                            EdgeSwipeService.reload(SettingsActivity.this);
                            toast("Ekran üstü izni verildi");
                            rebuild();
                        }
                    }
                });

        addClickRow(card, "Servisi yeniden başlat",
                "Kenar şeritlerini ve tuş dinleyicisini tazeler", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        EdgeSwipeService.reload(SettingsActivity.this);
                        toast("Servis yenilendi");
                    }
                });

        addClickRow(card, "Ayarları sıfırla",
                "Tüm atamaları ve tercihleri fabrika değerlerine döndürür",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmReset();
                    }
                });
    }

    private void buildFooter() {
        TextView footer = text(
                "MG4 Başlangıç  •  com.mg4.baslangic\n"
                        + "Bu uygulama launcher değildir; yalnızca uygulama çekmecesidir. "
                        + "Erişilebilirlik servisi kullanılmaz; geri tuşu sistem UID'siyle gönderilir.",
                11f, R.color.text_muted);
        footer.setPadding(0, dp(26), 0, dp(4));
        footer.setLineSpacing(dp(3), 1f);
        content.addView(footer, matchWrap());
    }

    // ---------------------------------------------------------------------
    // Eylem seçimleri
    // ---------------------------------------------------------------------

    private void chooseRightTarget() {
        final String[] items = {"Uygulama çekmecesi (kendi çekmecemiz)", "Bir uygulama seç…"};
        new AlertDialog.Builder(this)
                .setTitle("Sağ kaydırma hedefi")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            Prefs.setRightAction(SettingsActivity.this, Actions.DRAWER);
                            Prefs.setRightPackage(SettingsActivity.this, "");
                            EdgeSwipeService.reload(SettingsActivity.this);
                            rebuild();
                        } else {
                            pickApp("Sağ kaydırma için uygulama seç", REQ_RIGHT_APP);
                        }
                    }
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void chooseSwipeHeight() {
        final int[] values = {12, 16, 20, 24, 32, 40};
        String[] items = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            items[i] = values[i] + " dp";
        }
        new AlertDialog.Builder(this)
                .setTitle("Kaydırma alanı yüksekliği")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Prefs.setSwipeHeightDp(SettingsActivity.this, values[which]);
                        EdgeSwipeService.reload(SettingsActivity.this);
                        rebuild();
                    }
                })
                .show();
    }

    private void chooseLongPress() {
        final int[] values = {400, 500, 650, 800, 1000};
        String[] items = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            items[i] = values[i] + " ms";
        }
        new AlertDialog.Builder(this)
                .setTitle("Uzun basma süresi")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Prefs.setLongPressMs(SettingsActivity.this, values[which]);
                        rebuild();
                    }
                })
                .show();
    }

    private void choosePressType(final int code) {
        new AlertDialog.Builder(this)
                .setTitle(Keycodes.codeLabel(code))
                .setItems(new String[]{"Kısa basma", "Uzun basma"},
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                chooseAction(code, which == 1);
                            }
                        })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void chooseAction(final int code, final boolean longPress) {
        String currentPkg = KeyStore.get(this, code, longPress).pkg;
        final String[] labels = Actions.labels(this, currentPkg);
        new AlertDialog.Builder(this)
                .setTitle((longPress ? "Uzun" : "Kısa") + " basma  •  "
                        + Keycodes.label(code) + " (" + code + ")")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        int action = Actions.ALL[which];
                        if (action == Actions.OPEN_APP) {
                            pendingKeyCode = code;
                            pendingLongPress = longPress;
                            pickApp("Açılacak uygulamayı seç", REQ_KEY_APP);
                        } else {
                            KeyStore.set(SettingsActivity.this, code, longPress, action, "");
                            EdgeSwipeService.reload(SettingsActivity.this);
                            rebuild();
                        }
                    }
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void startKeyCapture() {
        if (captureArmed) {
            return;
        }
        captureArmed = true;
        capturePressedCode = -1;
        Prefs.setCaptureMode(this, true);

        captureReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (!captureArmed || intent == null) {
                    return;
                }
                int code = intent.getIntExtra("android.intent.extra.hardkey.keycode", -1);
                if (code == -1) {
                    code = intent.getIntExtra("keycode", -1);
                }
                if (code == -1) {
                    code = intent.getIntExtra("keyCode", -1);
                }
                if (code == -1) {
                    return;
                }
                boolean down = intent.getBooleanExtra("android.intent.extra.hardkey.down", false);
                if (!down) {
                    down = intent.getBooleanExtra("down", false);
                }
                boolean longPress = intent.getBooleanExtra(
                        "android.intent.extra.hardkey.longpress", false);
                if (!longPress) {
                    longPress = intent.getBooleanExtra("longpress", false);
                }

                if (longPress) {
                    finishKeyCapture(code, true);
                } else if (down) {
                    if (capturePressedCode < 0) {
                        capturePressedCode = code;
                    }
                } else if (capturePressedCode < 0 || capturePressedCode == code) {
                    finishKeyCapture(code, false);
                }
            }
        };

        try {
            ContextCompat.registerReceiver(this, captureReceiver,
                    new IntentFilter(EdgeSwipeService.HARDKEY_ACTION),
                    ContextCompat.RECEIVER_EXPORTED);
        } catch (Exception e) {
            captureReceiver = null;
        }

        captureDialog = new AlertDialog.Builder(this)
                .setTitle("Tuş öğren")
                .setMessage("Direksiyondaki bir tuşa basın.\n"
                        + "Kısa veya uzun basma algılanınca atama ekranı açılır.")
                .setNegativeButton("Vazgeç", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        cancelKeyCapture();
                    }
                })
                .setOnCancelListener(new DialogInterface.OnCancelListener() {
                    @Override
                    public void onCancel(DialogInterface dialog) {
                        cancelKeyCapture();
                    }
                })
                .show();
    }

    private void finishKeyCapture(final int code, final boolean longPress) {
        if (!captureArmed) {
            return;
        }
        captureArmed = false;
        Prefs.setCaptureMode(this, false);
        unregisterCaptureReceiver();
        if (captureDialog != null) {
            AlertDialog dialog = captureDialog;
            captureDialog = null;
            dialog.dismiss();
        }
        toast("Tuş algılandı: " + code);
        handler.post(new Runnable() {
            @Override
            public void run() {
                chooseAction(code, longPress);
            }
        });
    }

    private void cancelKeyCapture() {
        captureArmed = false;
        Prefs.setCaptureMode(this, false);
        unregisterCaptureReceiver();
        if (captureDialog != null) {
            AlertDialog dialog = captureDialog;
            captureDialog = null;
            dialog.dismiss();
        }
    }

    private void unregisterCaptureReceiver() {
        if (captureReceiver != null) {
            try {
                unregisterReceiver(captureReceiver);
            } catch (Exception ignored) {
            }
            captureReceiver = null;
        }
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle("Ayarları sıfırla")
                .setMessage("Tüm tuş atamaları ve tercihler silinecek. Emin misiniz?")
                .setPositiveButton("Sıfırla", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Prefs.reset(SettingsActivity.this);
                        EdgeSwipeService.reload(SettingsActivity.this);
                        rebuild();
                        toast("Ayarlar sıfırlandı");
                    }
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void pickApp(String title, int requestCode) {
        Intent intent = new Intent(this, AppPickerActivity.class);
        intent.putExtra(AppPickerActivity.EXTRA_TITLE, title);
        startActivityForResult(intent, requestCode);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) {
            return;
        }
        String pkg = data.getStringExtra(AppPickerActivity.EXTRA_PACKAGE);
        if (pkg == null || pkg.isEmpty()) {
            return;
        }
        if (requestCode == REQ_RIGHT_APP) {
            Prefs.setRightAction(this, Actions.OPEN_APP);
            Prefs.setRightPackage(this, pkg);
            EdgeSwipeService.reload(this);
        } else if (requestCode == REQ_KEY_APP && pendingKeyCode > 0) {
            KeyStore.set(this, pendingKeyCode, pendingLongPress, Actions.OPEN_APP, pkg);
            EdgeSwipeService.reload(this);
        }
        rebuild();
    }

    // ---------------------------------------------------------------------
    // Küçük yardımcılar
    // ---------------------------------------------------------------------

    private String rightTargetSummary() {
        int action = Prefs.rightAction(this);
        String pkg = Prefs.rightPackage(this);
        if (action == Actions.OPEN_APP) {
            if (pkg == null || pkg.isEmpty()) {
                return "Uygulama seçilmedi — çekmece kullanılır";
            }
            return "Uygulama: " + Actions.appLabel(this, pkg);
        }
        if (action == Actions.DRAWER) {
            return "Uygulama çekmecesi (kendi çekmecemiz)";
        }
        return Actions.label(this, action, pkg);
    }

    private List<Integer> keyCodes() {
        Set<Integer> set = new LinkedHashSet<>();
        for (int code : Keycodes.KNOWN) {
            set.add(code);
        }
        List<Integer> learned = new ArrayList<>(Prefs.learnedKeys(this));
        Collections.sort(learned);
        set.addAll(learned);
        return new ArrayList<>(set);
    }

    private void updateLastKey() {
        if (lastKeyValue == null) {
            return;
        }
        int code = Prefs.lastKeyCode(this);
        if (code < 0) {
            lastKeyValue.setText("Henüz tuş algılanmadı");
            return;
        }
        long ageSeconds = Math.max(0,
                (System.currentTimeMillis() - Prefs.lastKeyTime(this)) / 1000L);
        String press = Prefs.lastKeyLong(this) ? "uzun" : "kısa";
        String label = Keycodes.label(code);
        if (!label.contains(String.valueOf(code))) {
            label = label + " (" + code + ")";
        }
        lastKeyValue.setText(label + " • " + press + " • " + ageSeconds + " sn");
    }

    private void addSectionTitle(String title) {
        TextView view = text(title, 12f, R.color.accent);
        view.setLetterSpacing(0.2f);
        view.setPadding(dp(2), dp(26), 0, dp(8));
        content.addView(view, matchWrap());
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(4), dp(20), dp(4));

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.parseColor("#101923"));
        background.setCornerRadius(dp(18));
        background.setStroke(dp(1), Color.parseColor("#223142"));
        card.setBackground(background);

        content.addView(card, matchWrap());
        return card;
    }

    private void addSwitchRow(LinearLayout card, String title, String subtitle,
                              boolean checked, CompoundButton.OnCheckedChangeListener listener) {
        addDivider(card);
        LinearLayout row = rowBase();
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(title, 16f, R.color.text_primary));
        if (subtitle != null) {
            TextView sub = text(subtitle, 12f, R.color.text_secondary);
            sub.setPadding(0, dp(3), dp(12), 0);
            texts.addView(sub);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch toggle = new Switch(this);
        toggle.setChecked(checked);
        toggle.setOnCheckedChangeListener(listener);
        row.addView(toggle);
        card.addView(row, matchWrap());
    }

    private void addClickRow(LinearLayout card, String title, String subtitle,
                             View.OnClickListener listener) {
        addDivider(card);
        LinearLayout row = rowBase();
        row.setClickable(true);
        row.setOnClickListener(listener);
        setSelectableBackground(row);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(title, 16f, R.color.text_primary));
        if (subtitle != null) {
            TextView sub = text(subtitle, 12f, R.color.text_secondary);
            sub.setPadding(0, dp(3), dp(10), 0);
            sub.setLineSpacing(dp(2), 1f);
            texts.addView(sub);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = text("›", 24f, R.color.text_muted);
        chevron.setPadding(dp(6), 0, dp(2), 0);
        row.addView(chevron);
        card.addView(row, matchWrap());
    }

    private void addStatusRow(LinearLayout card, String title, String value,
                              boolean ok, String buttonText, View.OnClickListener listener) {
        addDivider(card);
        LinearLayout row = rowBase();
        row.addView(text(title, 16f, R.color.text_primary),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView state = text(value, 13f, ok ? R.color.accent : R.color.danger);
        state.setGravity(Gravity.END);
        row.addView(state);

        if (buttonText != null && listener != null) {
            TextView button = pill(buttonText);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMargins(dp(12), 0, 0, 0);
            button.setLayoutParams(params);
            button.setOnClickListener(listener);
            row.addView(button);
        }
        card.addView(row, matchWrap());
    }

    private LinearLayout rowBase() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(14), 0, dp(14));
        return row;
    }

    private void addDivider(LinearLayout card) {
        if (card.getChildCount() == 0) {
            return;
        }
        View divider = new View(this);
        divider.setBackgroundColor(Color.parseColor("#1B2836"));
        card.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
    }

    private void setSelectableBackground(View view) {
        TypedValue value = new TypedValue();
        if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground, value, true)) {
            view.setBackgroundResource(value.resourceId);
        }
    }

    private TextView pill(String label) {
        TextView view = text(label, 13f, R.color.text_primary);
        view.setBackgroundResource(R.drawable.bg_pill);
        view.setPadding(dp(16), dp(8), dp(16), dp(8));
        view.setClickable(true);
        return view;
    }

    private TextView text(String value, float size, int colorRes) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(getResources().getColor(colorRes, getTheme()));
        return view;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
