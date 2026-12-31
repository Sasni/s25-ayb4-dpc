package com.tadeusz.mydpc;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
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

    private void apply(Context context) {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager)
                context.getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName cn = new ComponentName(context, AdminReceiver.class);
            setGlobal(dpm, cn, "adb_enabled", "1");
            setGlobal(dpm, cn, "development_settings_enabled", "1");
            setGlobal(dpm, cn, "stay_on_while_plugged_in", "7");
            for (String pkg : HIDE_PKGS) hide(dpm, cn, pkg);
        } catch (Exception e) {
            Log.e(TAG, "apply failed: " + e);
        }
    }

    private void setGlobal(DevicePolicyManager dpm, ComponentName cn, String key, String val) {
        try {
            dpm.setGlobalSetting(cn, key, val);
            Log.d(TAG, "set " + key + "=" + val);
        } catch (Exception e) {
            Log.e(TAG, "setGlobal " + key + " failed: " + e);
        }
    }

    private void hide(DevicePolicyManager dpm, ComponentName cn, String pkg) {
        try {
            boolean ok = dpm.setApplicationHidden(cn, pkg, true);
            Log.d(TAG, "hide " + pkg + " -> " + ok);
        } catch (Exception e) {
            Log.e(TAG, "hide " + pkg + " failed: " + e);
        }
    }
}