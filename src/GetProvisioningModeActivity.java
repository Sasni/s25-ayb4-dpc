package com.tadeusz.mydpc;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.Intent;
import android.os.Bundle;

import java.util.ArrayList;

public class GetProvisioningModeActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent intent = getIntent();
        int mode = DevicePolicyManager.PROVISIONING_MODE_FULLY_MANAGED_DEVICE;
        ArrayList<Integer> allowed = intent.getIntegerArrayListExtra(
                DevicePolicyManager.EXTRA_PROVISIONING_ALLOWED_PROVISIONING_MODES);
        if (allowed != null) {
            if (allowed.contains(DevicePolicyManager.PROVISIONING_MODE_FULLY_MANAGED_DEVICE)) {
                mode = DevicePolicyManager.PROVISIONING_MODE_FULLY_MANAGED_DEVICE;
            } else if (allowed.contains(DevicePolicyManager.PROVISIONING_MODE_MANAGED_PROFILE)) {
                mode = DevicePolicyManager.PROVISIONING_MODE_MANAGED_PROFILE;
            } else if (allowed.size() > 0) {
                mode = allowed.get(0);
            }
        }
        Intent result = intent;
        result.putExtra(DevicePolicyManager.EXTRA_PROVISIONING_MODE, mode);
        setResult(RESULT_OK, result);
        finish();
    }
}