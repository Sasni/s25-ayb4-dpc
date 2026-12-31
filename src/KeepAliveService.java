package com.tadeusz.mydpc;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

public class KeepAliveService extends Service implements Runnable {
    private static final String TAG = "MyDPC";
    private static final String CH = "dpc";

    private volatile boolean running = true;
    private Thread thread;

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            NotificationManager nm = (NotificationManager)
                    getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(CH, "S25 DPC",
                    NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(ch);
            Notification n = new Notification.Builder(this, CH)
                    .setContentTitle("S25 DPC")
                    .setContentText("pilnuje adb_enabled")
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .build();
            startForeground(1, n);
        } catch (Throwable t) {
            Log.e(TAG, "notif: " + t);
        }
        thread = new Thread(this);
        thread.start();
    }

    @Override
    public void run() {
        while (running) {
            try {
                tick();
            } catch (Throwable t) {
                Log.e(TAG, "tick: " + t);
            }
            try {
                Thread.sleep(10000);
            } catch (InterruptedException e) {
                break;
            }
        }
    }

    private void tick() {
        DevicePolicyManager dpm = (DevicePolicyManager)
                getSystemService(Context.DEVICE_POLICY_SERVICE);
        ComponentName cn = new ComponentName(this, AdminReceiver.class);
        AdminReceiver.setGlobal(dpm, cn, "adb_enabled", "1");
        AdminReceiver.setGlobal(dpm, cn, "development_settings_enabled", "1");
        AdminReceiver.setGlobal(dpm, cn, "stay_on_while_plugged_in", "7");
        for (String pkg : new String[] {
                "com.sec.enterprise.knox.cloudmdm.smdms",
                "com.samsung.android.mdm" }) {
            AdminReceiver.hide(dpm, cn, pkg);
        }
        AdminReceiver.suspend(dpm, cn, new String[] {
                "com.sec.enterprise.knox.cloudmdm.smdms",
                "com.samsung.android.mdm" });
    }

    @Override
    public void onDestroy() {
        running = false;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}