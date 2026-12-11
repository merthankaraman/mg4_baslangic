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
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.mg4.baslangic.service.EdgeSwipeService;
import com.mg4.baslangic.settings.Actions;
import com.mg4.baslangic.settings.KeyStore;
import com.mg4.baslangic.settings.Keycodes;
import com.mg4.baslangic.settings.Prefs;

/**
 * İlk kurulum sihirbazı.
 *
 * <p>Kullanıcıya uygulamanın ne yaptığını anlatır, isteğe bağlı olarak bir
 * direksiyon tuşu kısayolu kurdurur. Böylece ilk kurulumdan sonra Ayarlar'a
 * girmek zorunda kalmaz.</p>
 */
public class OnboardingActivity extends Activity {

    private static final int REQ_PICK_APP = 301;

    private static final int S_WELCOME = 0;
    private static final int S_SHORTCUT = 1;
    private static final int S_TARGET = 2;
    private static final int S_METHOD = 3;
    private static final int S_KEYLIST = 4;
    private static final int S_CAPTURE = 5;
    private static final int S_DONE = 6;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private LinearLayout card;
    private TextView captureStatus;

    private int step = S_WELCOME;
    private int targetAction = Actions.DRAWER;
    private String targetPackage = "";

    private boolean captureArmed;
    private int capturePressedCode = -1;
    private BroadcastReceiver captureReceiver;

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

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setGravity(Gravity.CENTER_HORIZONTAL);
        wrapper.setPadding(dp(32), dp(22), dp(32), dp(22));
        scroll.addView(wrapper, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(46), dp(36), dp(46), dp(38));

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.parseColor("#101923"));
        background.setCornerRadius(dp(24));
        background.setStroke(dp(1), Color.parseColor("#2A3C4E"));
        card.setBackground(background);

        int cardWidth = Math.max(dp(300),
                Math.min(getResources().getDisplayMetrics().widthPixels - dp(64), dp(1180)));
        wrapper.addView(card, new LinearLayout.LayoutParams(
                cardWidth, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(scroll);
        showWelcome();
    }

    @Override
    protected void onPause() {
        if (captureArmed) {
            cancelCapture();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        cancelCapture();
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK_APP) {
            return;
        }
        if (resultCode == RESULT_OK && data != null) {
            String pkg = data.getStringExtra(AppPickerActivity.EXTRA_PACKAGE);
            if (pkg != null && !pkg.isEmpty()) {
                targetAction = Actions.OPEN_APP;
                targetPackage = pkg;
                showMethod();
                return;
            }
        }
        showTarget();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (captureArmed) {
            int code = event.getKeyCode();
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                capturePressedCode = code;
                if (event.getRepeatCount() > 0 || event.isLongPress()) {
                    finishCapture(code, true);
                    return super.dispatchKeyEvent(event);
                }
            } else if (event.getAction() == KeyEvent.ACTION_UP && capturePressedCode == code) {
                finishCapture(code, false);
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (captureArmed) {
            cancelCapture();
            showMethod();
            return;
        }
        switch (step) {
            case S_WELCOME:
                finish();
                break;
            case S_SHORTCUT:
                showWelcome();
                break;
            case S_TARGET:
                showShortcutQuestion();
                break;
            case S_METHOD:
                showTarget();
                break;
            case S_KEYLIST:
                showMethod();
                break;
            case S_DONE:
                finish();
                break;
            default:
                finish();
                break;
        }
    }

    // ---------------------------------------------------------------------
    // Adımlar
    // ---------------------------------------------------------------------

    private void showWelcome() {
        step = S_WELCOME;
        begin("Hoş geldiniz",
                "Bu uygulama bir launcher değildir; mevcut başlatıcınız (Agama vb.) kalır.\n\n"
                        + "• Sağ alt köşeden yukarı kaydırınca uygulama çekmecesi açılır.\n"
                        + "• Sol alt köşeden yukarı kaydırınca geri tuşu gönderilir.\n"
                        + "• Direksiyon tuşlarına kısa/uzun basma atayabilirsiniz.\n\n"
                        + "İlk kurulumda isterseniz bir tuş kısayolu kuralım; sonra Ayarlar'a "
                        + "girmenize gerek kalmaz.");
        addPrimary("Başla", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showShortcutQuestion();
            }
        });
        addSecondary("Şimdilik geç", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                skipOnboarding();
            }
        });
    }

    private void showShortcutQuestion() {
        step = S_SHORTCUT;
        begin("Kısayol kurmak ister misiniz?",
                "Direksiyondaki bir tuşa basınca uygulama çekmecesi veya seçtiğiniz "
                        + "bir uygulama açılsın. Tuşun orijinal işlevi korunur.");
        addPrimary("Evet, kısayol kur", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTarget();
            }
        });
        addSecondary("Hayır, sonra ayarlardan yaparım", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                skipOnboarding();
            }
        });
    }

    private void showTarget() {
        step = S_TARGET;
        begin("Kısayol neyi açsın?",
                "Kısayolun hedefini seçin. İsterseniz kendi uygulama çekmecemizi, "
                        + "isterseniz kurulu bir uygulamayı açabilirsiniz.");
        addOption("Uygulama çekmecesi",
                "Kendi uygulama çekmecemiz açılır", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        targetAction = Actions.DRAWER;
                        targetPackage = "";
                        showMethod();
                    }
                });
        addOption("Başka bir uygulama",
                "Listeden seçeceğiniz uygulama açılır", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        pickApp();
                    }
                });
        addSecondary("Geri", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showShortcutQuestion();
            }
        });
    }

    private void showMethod() {
        step = S_METHOD;
        begin("Nasıl açılsın?",
                "Hedef: " + targetLabel() + "\n\nKısayolu bir tuşa atamanın iki yolu var.");
        addOption("Tuş seç",
                "Listeden tuşu ve kısa/uzun basmayı seçin", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showKeyList();
                    }
                });
        addOption("Tuş kaydet",
                "Direksiyondaki tuşa basın, otomatik algılansın", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startCapture();
                    }
                });
        addSecondary("Geri", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTarget();
            }
        });
    }

    private void showKeyList() {
        step = S_KEYLIST;
        begin("Tuş seç", "Kısayolun açılacağı tuşu seçin.");
        for (final int code : Keycodes.KNOWN) {
            addOption(Keycodes.label(code), "Kod " + code, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showPressDialog(code);
                }
            });
        }
        addSecondary("Geri", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMethod();
            }
        });
    }

    private void showPressDialog(final int code) {
        new AlertDialog.Builder(this)
                .setTitle(Keycodes.codeLabel(code))
                .setItems(new String[]{"Kısa basma", "Uzun basma"},
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                saveBinding(code, which == 1);
                            }
                        })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void startCapture() {
        if (captureArmed) {
            return;
        }
        captureArmed = true;
        capturePressedCode = -1;
        Prefs.setCaptureMode(this, true);
        registerCaptureReceiver();

        step = S_CAPTURE;
        begin("Tuş kaydet",
                "Direksiyondaki bir tuşa basın.\nKısa veya uzun basma otomatik algılanır.");
        captureStatus = text("Bekleniyor…", 18f, R.color.accent);
        captureStatus.setPadding(0, dp(18), 0, dp(18));
        card.addView(captureStatus, matchWrap());
        addSecondary("Vazgeç", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cancelCapture();
                showMethod();
            }
        });
    }

    private void showDone(int code, boolean longPress) {
        step = S_DONE;
        begin("Kurulum tamam!", "Kısayol kaydedildi. Artık bu tuşu kullanabilirsiniz.");

        LinearLayout summary = new LinearLayout(this);
        summary.setOrientation(LinearLayout.VERTICAL);
        summary.setPadding(dp(20), dp(16), dp(20), dp(16));

        GradientDrawable summaryBg = new GradientDrawable();
        summaryBg.setColor(Color.parseColor("#0B141C"));
        summaryBg.setCornerRadius(dp(14));
        summaryBg.setStroke(dp(1), Color.parseColor("#223142"));
        summary.setBackground(summaryBg);

        summary.addView(text(Keycodes.codeLabel(code), 17f, R.color.text_primary));
        summary.addView(text((longPress ? "Uzun" : "Kısa") + " basma", 13f,
                R.color.text_secondary));
        TextView target = text("→ " + targetLabel(), 15f, R.color.accent);
        target.setPadding(0, dp(6), 0, 0);
        summary.addView(target);
        LinearLayout.LayoutParams summaryParams = matchWrap();
        summaryParams.topMargin = dp(10);
        card.addView(summary, summaryParams);

        addPrimary("Uygulama çekmecesine git", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        addSecondary("Ayarları aç", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(OnboardingActivity.this, SettingsActivity.class));
                finish();
            }
        });
    }

    // ---------------------------------------------------------------------
    // Kayıt / çıkış
    // ---------------------------------------------------------------------

    private void saveBinding(int code, boolean longPress) {
        if (targetAction == Actions.OPEN_APP
                && (targetPackage == null || targetPackage.isEmpty())) {
            targetAction = Actions.DRAWER;
        }
        KeyStore.set(this, code, longPress, targetAction, targetPackage);
        EdgeSwipeService.reload(this);
        Prefs.setOnboardingDone(this, true);
        showDone(code, longPress);
    }

    private void skipOnboarding() {
        Prefs.setOnboardingDone(this, true);
        Toast.makeText(this, "Daha sonra Ayarlar → Yeni tuş öğren ile kurabilirsiniz.",
                Toast.LENGTH_LONG).show();
        finish();
    }

    private void pickApp() {
        Intent intent = new Intent(this, AppPickerActivity.class);
        intent.putExtra(AppPickerActivity.EXTRA_TITLE, "Kısayol için uygulama seç");
        startActivityForResult(intent, REQ_PICK_APP);
    }

    private String targetLabel() {
        if (targetAction == Actions.OPEN_APP) {
            return "Uygulama: " + Actions.appLabel(this, targetPackage);
        }
        return "Uygulama çekmecesi";
    }

    // ---------------------------------------------------------------------
    // Tuş yakalama
    // ---------------------------------------------------------------------

    private void registerCaptureReceiver() {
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
                    finishCapture(code, true);
                } else if (down) {
                    if (capturePressedCode < 0) {
                        capturePressedCode = code;
                    }
                } else if (capturePressedCode < 0 || capturePressedCode == code) {
                    finishCapture(code, false);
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
    }

    private void finishCapture(final int code, final boolean longPress) {
        if (!captureArmed) {
            return;
        }
        captureArmed = false;
        Prefs.setCaptureMode(this, false);
        unregisterCaptureReceiver();
        handler.post(new Runnable() {
            @Override
            public void run() {
                saveBinding(code, longPress);
            }
        });
    }

    private void cancelCapture() {
        captureArmed = false;
        Prefs.setCaptureMode(this, false);
        unregisterCaptureReceiver();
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

    // ---------------------------------------------------------------------
    // UI yardımcıları
    // ---------------------------------------------------------------------

    private void begin(String title, String description) {
        card.removeAllViews();

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView brand = text("MG4 BAŞLANGIÇ", 12f, R.color.accent);
        brand.setLetterSpacing(0.24f);
        top.addView(brand, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        top.addView(text("v" + BuildConfig.VERSION_NAME, 11f, R.color.text_muted));
        card.addView(top, matchWrap());

        TextView titleView = text(title, 32f, R.color.text_primary);
        titleView.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        titleView.setPadding(0, dp(18), 0, dp(10));
        card.addView(titleView, matchWrap());

        TextView descView = text(description, 15f, R.color.text_secondary);
        descView.setLineSpacing(dp(4), 1f);
        card.addView(descView, matchWrap());
    }

    private void addPrimary(String label, View.OnClickListener listener) {
        TextView button = text(label, 16f, R.color.bg_deep);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);
        button.setBackgroundResource(R.drawable.bg_primary);
        button.setPadding(dp(18), dp(14), dp(18), dp(14));
        button.setClickable(true);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(20);
        card.addView(button, params);
    }

    private void addSecondary(String label, View.OnClickListener listener) {
        TextView button = text(label, 14f, R.color.text_secondary);
        button.setGravity(Gravity.CENTER);
        button.setBackgroundResource(R.drawable.bg_pill);
        button.setPadding(dp(18), dp(12), dp(18), dp(12));
        button.setClickable(true);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(10);
        card.addView(button, params);
    }

    private void addOption(String title, String subtitle, View.OnClickListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(14), dp(18), dp(14));
        row.setBackgroundResource(R.drawable.bg_app_item);
        row.setClickable(true);
        row.setOnClickListener(listener);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(title, 17f, R.color.text_primary));
        if (subtitle != null) {
            TextView sub = text(subtitle, 12f, R.color.text_secondary);
            sub.setPadding(0, dp(3), 0, 0);
            texts.addView(sub);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = text("›", 24f, R.color.text_muted);
        chevron.setPadding(dp(8), 0, 0, 0);
        row.addView(chevron);

        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(10);
        card.addView(row, params);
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
}
