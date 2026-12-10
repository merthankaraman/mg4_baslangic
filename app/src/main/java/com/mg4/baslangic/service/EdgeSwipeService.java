package com.mg4.baslangic.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import androidx.core.content.ContextCompat;

import com.mg4.baslangic.MainActivity;
import com.mg4.baslangic.R;
import com.mg4.baslangic.settings.Actions;
import com.mg4.baslangic.settings.Prefs;
import com.mg4.baslangic.system.OverlayPermission;

/**
 * Kenar kaydırma şeritleri ve SAIC hardkey dinleyicisi.
 *
 * <p>Sol alt köşeden yukarı kaydırma = geri, sağ alt köşeden yukarı kaydırma =
 * uygulama çekmecesi (veya seçilen uygulama). Erişilebilirlik servisi kullanılmaz;
 * geri tuşu INJECT_EVENTS ile sistem UID'sinden gönderilir.</p>
 */
public class EdgeSwipeService extends Service {

    private static final String TAG = "MG4_SERVICE";
    private static final String CHANNEL_ID = "mg4_baslangic_service";
    private static final int NOTIFICATION_ID = 4101;

    public static final String ACTION_RELOAD = "com.mg4.baslangic.action.RELOAD";
    public static final String HARDKEY_ACTION = "com.saic.keyevent.hardkey.report";

    private static final int SWIPE_THRESHOLD_DP = 36;

    private WindowManager windowManager;
    private View leftStrip;
    private View rightStrip;
    private BroadcastReceiver hardkeyReceiver;
    private boolean receiverRegistered;

    public static void start(Context context) {
        Intent intent = new Intent(context, EdgeSwipeService.class);
        try {
            context.startForegroundService(intent);
        } catch (Exception e) {
            Log.w(TAG, "servis başlatılamadı: " + e.getMessage());
        }
    }

    public static void reload(Context context) {
        Intent intent = new Intent(context, EdgeSwipeService.class);
        intent.setAction(ACTION_RELOAD);
        try {
            context.startForegroundService(intent);
        } catch (Exception e) {
            Log.w(TAG, "servis yenilenemedi: " + e.getMessage());
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        createChannel();
        startForeground(NOTIFICATION_ID, buildNotification());
        registerHardkeyReceiver();
        refreshStrips();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_RELOAD.equals(intent.getAction())) {
            refreshStrips();
        }
        return START_STICKY;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        refreshStrips();
    }

    @Override
    public void onDestroy() {
        removeStrips();
        if (receiverRegistered && hardkeyReceiver != null) {
            try {
                unregisterReceiver(hardkeyReceiver);
            } catch (Exception ignored) {
            }
            receiverRegistered = false;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    // ---------------------------------------------------------------------
    // Bildirim
    // ---------------------------------------------------------------------

    private void createChannel() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "MG4 Başlangıç", NotificationManager.IMPORTANCE_MIN);
        channel.setDescription("Kenar kaydırma ve direksiyon tuşu dinleyicisi");
        channel.setShowBadge(false);
        channel.setSound(null, null);
        manager.createNotificationChannel(channel);
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pending = PendingIntent.getActivity(
                this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("MG4 Başlangıç")
                .setContentText("Kenar kaydırma ve tuş dinleme etkin")
                .setSmallIcon(R.drawable.ic_stat)
                .setContentIntent(pending)
                .setOngoing(true)
                .build();
    }

    // ---------------------------------------------------------------------
    // Hardkey dinleyicisi (do not remap: sadece dinler)
    // ---------------------------------------------------------------------

    private void registerHardkeyReceiver() {
        hardkeyReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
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

                Prefs.recordLastKey(EdgeSwipeService.this, code, longPress, "hardkey");
                HardkeyRouter.handle(EdgeSwipeService.this, code, down || longPress, longPress);
            }
        };

        try {
            IntentFilter filter = new IntentFilter(HARDKEY_ACTION);
            ContextCompat.registerReceiver(this, hardkeyReceiver, filter,
                    ContextCompat.RECEIVER_EXPORTED);
            receiverRegistered = true;
            Log.i(TAG, "hardkey dinleyicisi kayıtlı: " + HARDKEY_ACTION);
        } catch (Exception e) {
            Log.w(TAG, "hardkey dinleyicisi kayıt edilemedi: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------------
    // Kenar kaydırma şeritleri
    // ---------------------------------------------------------------------

    private void refreshStrips() {
        removeStrips();
        if (!Prefs.gesturesEnabled(this)) {
            return;
        }
        if (!OverlayPermission.canDraw(this)) {
            boolean granted = OverlayPermission.grantViaAppOps(this);
            if (!granted) {
                Log.w(TAG, "ekran üstü izni yok; kenar kaydırma devre dışı");
                return;
            }
        }
        if (windowManager == null) {
            windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        }
        if (windowManager == null) {
            return;
        }

        try {
            Point size = screenSize();
            int half = Math.max(1, size.x / 2);
            int height = Math.max(1,
                    Math.round(Prefs.swipeHeightDp(this) * getResources().getDisplayMetrics().density));

            leftStrip = createStrip(true, half, height);
            rightStrip = createStrip(false, half, height);
            windowManager.addView(leftStrip, stripParams(true, half, height));
            windowManager.addView(rightStrip, stripParams(false, half, height));
            Log.i(TAG, "kenar şeritleri eklendi: " + half + "x" + height);
        } catch (Exception e) {
            Log.w(TAG, "kenar şeritleri eklenemedi: " + e.getMessage());
        }
    }

    private WindowManager.LayoutParams stripParams(boolean left, int width, int height) {
        int type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                width,
                height,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.BOTTOM | (left ? Gravity.LEFT : Gravity.RIGHT);
        params.x = 0;
        params.y = 0;
        params.setTitle("MG4 swipe " + (left ? "left" : "right"));
        return params;
    }

    @SuppressLint("ClickableViewAccessibility")
    private View createStrip(final boolean left, int width, int height) {
        View view = new View(this);
        // Neredeyse tamamen saydam; dokunmayı yakalayabilmesi için renk gerekir.
        view.setBackgroundColor(0x01000000);

        final int threshold = Math.max(24,
                Math.round(SWIPE_THRESHOLD_DP * getResources().getDisplayMetrics().density));
        view.setOnTouchListener(new View.OnTouchListener() {
            private float downX;
            private float downY;
            private boolean tracking;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        downY = event.getRawY();
                        tracking = true;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (tracking) {
                            tracking = false;
                            float dx = event.getRawX() - downX;
                            float dy = event.getRawY() - downY;
                            if (dy <= -threshold && Math.abs(dy) > Math.abs(dx)) {
                                trigger(left);
                            }
                        }
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        tracking = false;
                        return true;
                    default:
                        return false;
                }
            }
        });
        return view;
    }

    private void trigger(boolean leftStripTouched) {
        boolean swapped = Prefs.swapSides(this);
        boolean backAction = leftStripTouched != swapped; // varsayılan: sol = geri
        if (backAction) {
            Actions.execute(this, Actions.BACK, "");
        } else {
            int action = Prefs.rightAction(this);
            String pkg = Prefs.rightPackage(this);
            if (action == Actions.OPEN_APP && (pkg == null || pkg.isEmpty())) {
                action = Actions.DRAWER;
            }
            Actions.execute(this, action, pkg);
        }
    }

    private void removeStrips() {
        if (windowManager == null) {
            return;
        }
        if (leftStrip != null) {
            try {
                windowManager.removeView(leftStrip);
            } catch (Exception ignored) {
            }
            leftStrip = null;
        }
        if (rightStrip != null) {
            try {
                windowManager.removeView(rightStrip);
            } catch (Exception ignored) {
            }
            rightStrip = null;
        }
    }

    private Point screenSize() {
        Point point = new Point();
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                Rect bounds = windowManager.getCurrentWindowMetrics().getBounds();
                point.set(bounds.width(), bounds.height());
            } else {
                Display display = windowManager.getDefaultDisplay();
                display.getRealSize(point);
            }
        } catch (Throwable t) {
            DisplayMetrics metrics = getResources().getDisplayMetrics();
            point.set(metrics.widthPixels, metrics.heightPixels);
        }
        return point;
    }
}
