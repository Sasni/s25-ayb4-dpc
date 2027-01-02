package com.tadeusz.mydpc;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.app.admin.SystemUpdatePolicy;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

public class AdminReceiver extends DeviceAdminReceiver {
    private static final String TAG = "MyDPC";

    private static final String[] HIDE_PKGS = {
        "com.sec.enterprise.knox.cloudmdm.smdms",
        "com.samsung.android.mdm"
    };

    @Override
    public void onEnabled(Context context, Intent intent) {
        apply(context);
    }

    @Override
    public void onDisabled(Context context, Intent intent) {
        Log.d(TAG, "disabled");
    }

    @Override
    public CharSequence onDisableRequested(Context context, Intent intent) {
        return "Remove device owner?";
    }

    @Override
    public void onProfileProvisioningComplete(Context context, Intent intent) {
        apply(context);
    }

    public static void apply(Context context) {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager)
                context.getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName cn = new ComponentName(context, AdminReceiver.class);
            Log.d(TAG, "apply do=" + dpm.isDeviceOwnerApp(context.getPackageName()));
            setGlobal(dpm, cn, "adb_enabled", "1");
            setGlobal(dpm, cn, "development_settings_enabled", "1");
            setGlobal(dpm, cn, "stay_on_while_plugged_in", "7");
            try {
                boolean g = dpm.setPermissionGrantState(cn, context.getPackageName(),
                        "android.permission.POST_NOTIFICATIONS",
                        DevicePolicyManager.PERMISSION_GRANT_STATE_GRANTED);
                Log.d(TAG, "grant POST_NOTIFICATIONS -> " + g);
            } catch (Exception e) {
                Log.e(TAG, "grant POST_NOTIFICATIONS failed: " + e);
            }
            for (String pkg : HIDE_PKGS) hide(dpm, cn, pkg);
            suspend(dpm, cn, HIDE_PKGS);
            allowSmartSwitch(dpm, cn);
            postponeOta(dpm, cn);
            try {
                context.startForegroundService(new Intent(context, KeepAliveService.class));
                Log.d(TAG, "fgs requested");
            } catch (Throwable t) {
                Log.e(TAG, "fgs failed: " + t);
            }
        } catch (Exception e) {
            Log.e(TAG, "apply failed: " + e);
        }
    }

    static void setGlobal(DevicePolicyManager dpm, ComponentName cn, String key, String val) {
        try {
            dpm.setGlobalSetting(cn, key, val);
            Log.d(TAG, "set " + key + "=" + val);
        } catch (Exception e) {
            Log.e(TAG, "setGlobal " + key + " failed: " + e);
        }
    }

    static void hide(DevicePolicyManager dpm, ComponentName cn, String pkg) {
        try {
            boolean ok = dpm.setApplicationHidden(cn, pkg, true);
            Log.d(TAG, "hide " + pkg + " -> " + ok);
        } catch (Exception e) {
            Log.e(TAG, "hide " + pkg + " failed: " + e);
        }
    }

    static void suspend(DevicePolicyManager dpm, ComponentName cn, String[] pkgs) {
        try {
            String[] failed = dpm.setPackagesSuspended(cn, pkgs, true);
            Log.d(TAG, "suspend failed list: " + java.util.Arrays.toString(failed));
        } catch (Exception e) {
            Log.e(TAG, "suspend failed: " + e);
        }
    }

    static void allowSmartSwitch(DevicePolicyManager dpm, ComponentName cn) {
        try {
            Bundle b = new Bundle();
            b.putBoolean("allow_run", true);
            dpm.setApplicationRestrictions(cn, "com.sec.android.easyMover", b);
            Log.d(TAG, "allow smart switch set");
        } catch (Exception e) {
            Log.e(TAG, "allow smart switch failed: " + e);
        }
        try {
            dpm.setBackupServiceEnabled(cn, true);
            Log.d(TAG, "backup service enabled");
        } catch (Exception e) {
            Log.e(TAG, "backup service failed: " + e);
        }
    }

    static void postponeOta(DevicePolicyManager dpm, ComponentName cn) {
        try {
            dpm.setSystemUpdatePolicy(cn, SystemUpdatePolicy.createPostponeInstallPolicy());
            Log.d(TAG, "system update policy postponed");
        } catch (Exception e) {
            Log.e(TAG, "setSystemUpdatePolicy failed: " + e);
        }
    }
}