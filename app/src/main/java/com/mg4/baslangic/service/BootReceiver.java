package com.mg4.baslangic.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Açılışta kenar kaydırma / tuş dinleme servisini başlatır. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
                && !"android.intent.action.QUICKBOOT_POWERON".equals(action)
                && !"com.htc.intent.action.QUICKBOOT_POWERON".equals(action)) {
            return;
        }
        EdgeSwipeService.start(context.getApplicationContext());
    }
}
