package com.mg4.baslangic;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.mg4.baslangic.model.AppInfo;
import com.mg4.baslangic.model.AppRepository;
import com.mg4.baslangic.service.EdgeSwipeService;
import com.mg4.baslangic.settings.Actions;
import com.mg4.baslangic.settings.Prefs;
import com.mg4.baslangic.system.OverlayPermission;
import com.mg4.baslangic.ui.AppGridAdapter;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Uygulama çekmecesi.
 *
 * <p>Bu ekran HOME/launcher değildir. Sağ alt köşeden yukarı kaydırıldığında,
 * masaüstü kısayolundan veya bildirimden açılan normal bir uygulama gibi
 * çalışır; tüm başlatılabilir uygulamaları ızgarada gösterir.</p>
 */
public class MainActivity extends Activity implements AppGridAdapter.Listener {

    private static final long RELOAD_INTERVAL_MS = 2500L;
    private static final Locale TR = new Locale("tr", "TR");

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", TR);
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("d MMMM EEEE", TR);

    private TextView clock;
    private TextView date;
    private TextView appCount;
    private TextView empty;
    private TextView hintLeft;
    private TextView hintRight;
    private ProgressBar progress;
    private RecyclerView appGrid;
    private AppGridAdapter adapter;
    private GridLayoutManager gridLayoutManager;
    private int gridColumns;

    private volatile boolean loading;
    private long lastLoadAt;
    private boolean onboardingLaunched;

    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            handler.postDelayed(this, 15000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        applyImmersive();
        setContentView(R.layout.activity_main);

        clock = findViewById(R.id.clock);
        date = findViewById(R.id.date);
        appCount = findViewById(R.id.appCount);
        empty = findViewById(R.id.empty);
        hintLeft = findViewById(R.id.hintLeft);
        hintRight = findViewById(R.id.hintRight);
        progress = findViewById(R.id.progress);
        appGrid = findViewById(R.id.appGrid);

        ImageButton settings = findViewById(R.id.btnSettings);
        settings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });

        View close = findViewById(R.id.btnClose);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        adapter = new AppGridAdapter(this, this);
        gridColumns = computeColumns();
        gridLayoutManager = new GridLayoutManager(this, gridColumns);
        appGrid.setLayoutManager(gridLayoutManager);
        appGrid.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                updateGridColumns(right - left);
            }
        });
        final int space = dp(5);
        appGrid.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(android.graphics.Rect outRect, View view,
                                       RecyclerView parent, RecyclerView.State state) {
                outRect.set(space, space, space, space);
            }
        });
        appGrid.setAdapter(adapter);
        appGrid.setItemAnimator(null);

        updateClock();
        updateHints();
        loadApps();

        // Ekran üstü iznini sistem UID'siyle otomatik ver; sonra servisi tazele.
        new Thread(new Runnable() {
            @Override
            public void run() {
                if (OverlayPermission.ensure(getApplicationContext())) {
                    EdgeSwipeService.reload(getApplicationContext());
                }
            }
        }, "mg4-overlay").start();

        EdgeSwipeService.start(this);

        // İlk kurulumda sihirbazı aç (bir kez).
        if (!Prefs.onboardingDone(this) && !onboardingLaunched) {
            onboardingLaunched = true;
            startActivity(new Intent(this, OnboardingActivity.class));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyImmersive();
        handler.removeCallbacks(clockTick);
        handler.post(clockTick);
        updateHints();
        if (System.currentTimeMillis() - lastLoadAt > RELOAD_INTERVAL_MS) {
            loadApps();
        }
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(clockTick);
        super.onPause();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        updateHints();
        loadApps();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        applyImmersive();
        updateGridColumns(appGrid.getWidth());
        updateHints();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        // Tuş öğrenme için ham kayıt. Orijinal davranış korunur; olay tüketilmez.
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            Prefs.recordLastKey(this, event.getKeyCode(), false, "activity");
        }
        return super.dispatchKeyEvent(event);
    }

    // ---------------------------------------------------------------------
    // Uygulama çekmecesi
    // ---------------------------------------------------------------------

    private void loadApps() {
        if (loading) {
            return;
        }
        loading = true;
        lastLoadAt = System.currentTimeMillis();
        progress.setVisibility(View.VISIBLE);
        empty.setVisibility(View.GONE);

        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<AppInfo> apps = AppRepository.load(MainActivity.this);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        loading = false;
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        adapter.setItems(apps);
                        appCount.setText(apps.size() + " uygulama");
                        progress.setVisibility(View.GONE);
                        if (apps.isEmpty()) {
                            empty.setText(R.string.no_apps);
                            empty.setVisibility(View.VISIBLE);
                        } else {
                            empty.setVisibility(View.GONE);
                        }
                    }
                });
            }
        }, "mg4-apps").start();
    }

    @Override
    public void onAppClick(AppInfo app) {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.setComponent(new ComponentName(app.packageName, app.activityName));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Açılamadı: " + app.label, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onAppLongClick(AppInfo app) {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + app.packageName));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, app.label, Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------------------------------------------------------------
    // Başlık / ipuçları
    // ---------------------------------------------------------------------

    private void updateClock() {
        Date now = new Date();
        clock.setText(timeFormat.format(now));
        String formatted = dateFormat.format(now);
        if (!formatted.isEmpty()) {
            formatted = Character.toUpperCase(formatted.charAt(0)) + formatted.substring(1);
        }
        date.setText(formatted);
    }

    private void updateHints() {
        String target = targetLabel();
        if (Prefs.swapSides(this)) {
            hintLeft.setText("↑ " + target);
            hintRight.setText("↑ Geri");
        } else {
            hintLeft.setText("↑ Geri");
            hintRight.setText("↑ " + target);
        }
    }

    private String targetLabel() {
        int action = Prefs.rightAction(this);
        String pkg = Prefs.rightPackage(this);
        if (action == Actions.OPEN_APP && (pkg == null || pkg.isEmpty())) {
            return "Uygulamalar";
        }
        if (action == Actions.DRAWER) {
            return "Uygulamalar";
        }
        if (action == Actions.OPEN_APP) {
            return Actions.appLabel(this, pkg);
        }
        return Actions.label(this, action, pkg);
    }

    private void applyImmersive() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    private int computeColumns() {
        int widthDp = getResources().getConfiguration().screenWidthDp;
        return Math.max(5, Math.min(8, widthDp / 180));
    }

    private void updateGridColumns(int widthPx) {
        if (gridLayoutManager == null || widthPx <= 0) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        int widthDp = Math.round(widthPx / density);
        int columns = Math.max(5, Math.min(8, widthDp / 180));
        if (columns != gridColumns) {
            gridColumns = columns;
            gridLayoutManager.setSpanCount(columns);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
