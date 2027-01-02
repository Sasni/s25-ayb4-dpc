# s25-ayb4-dpc

Minimal device-owner provisioning DPC for the Galaxy S25 SM-S931B
(S931BXXU1AYB4, Android 15 / One UI 7) servicing flow. Used as the DPC
component in the provisioning QR.

- Package: `com.tadeusz.mydpc`
- Device admin receiver: `com.tadeusz.mydpc/com.tadeusz.mydpc.AdminReceiver`
- APK: `s25-dpc.apk` (16861 bytes)
- SHA-256: `c474fc4354ea3c68a458d7c1d8de55c595b5a004b0b8ffb12d67435250583985`
- Provisioning QR checksum (base64url): `xHT8Q1TqPGikWNfB2N5VxZW1oASwuP-xLWdDUlBYOYU=`
- Signing cert SHA-256: `4f30aedc8a1925fa6d29905d15d2717e6592d536932cf18c810a321193d57fb2`

## Components

- `AdminReceiver` - device admin receiver; `onEnabled` and
  `onProfileProvisioningComplete` call `apply()`. `apply()` also sets the
  Smart Switch managed configuration `allow_run=true` and enables the backup
  service (see below).
- `GetProvisioningModeActivity` - handles `android.app.action.GET_PROVISIONING_MODE`.
  Returns `EXTRA_PROVISIONING_MODE = PROVISIONING_MODE_FULLY_MANAGED_DEVICE`
  (honours `EXTRA_PROVISIONING_ALLOWED_PROVISIONING_MODES` when present).
- `AdminPolicyComplianceActivity` - handles
  `android.app.action.ADMIN_POLICY_COMPLIANCE`; returns `RESULT_OK`.
- `KeepAliveService` - foreground service (`specialUse`); every 10 s calls
  `setGlobalSetting(adb_enabled=1, development_settings_enabled=1,
  stay_on_while_plugged_in=7)` and retries `setApplicationHidden` +
  `setPackagesSuspended` on `com.sec.enterprise.knox.cloudmdm.smdms` and
  `com.samsung.android.mdm`; logs results under tag `MyDPC`.
- `BootReceiver` - `BOOT_COMPLETED` and `MY_PACKAGE_REPLACED` -> `apply()` and
  starts the service.

Both provisioning activities are required by SetupWizard since Android 12:
without them the QR flow ends with "Something went wrong" and only a Reset
button (v1/v2 behaviour).

## What apply() does

- `setGlobalSetting`: `adb_enabled=1`, `development_settings_enabled=1`,
  `stay_on_while_plugged_in=7`
- `setPermissionGrantState` POST_NOTIFICATIONS granted
- `setApplicationHidden(true)` on `com.sec.enterprise.knox.cloudmdm.smdms`,
  `com.samsung.android.mdm`
- `setPackagesSuspended(true)` on the same two packages
- `setSystemUpdatePolicy(createPostponeInstallPolicy())` - OTA postponed
- `setApplicationRestrictions(com.sec.android.easyMover, allow_run=true)`
- `setBackupServiceEnabled(true)`
- starts `KeepAliveService`

## Test result - 2027-01-01, SM-S931B, S931BXXU1AYB4 (Android 15, One UI 7)

QR provisioning with this APK completes setup; DPC becomes Device Owner.
Observed over adb after setup and after `adb reboot`:

- Device Owner: `com.tadeusz.mydpc/.AdminReceiver`
- `logcat MyDPC`:
  `hide com.sec.enterprise.knox.cloudmdm.smdms -> true`,
  `hide com.samsung.android.mdm -> true`, `suspend failed list: []`
- `dumpsys package com.sec.enterprise.knox.cloudmdm.smdms`:
  `hidden=true suspended=true`
- settings: `adb_enabled=1`, `device_provisioned=1`, `user_setup_complete=1`
- after `adb reboot`: ADB is back in ~35 s (BootReceiver + KeepAliveService),
  launcher is on top, Settings opens; KES stays hidden+suspended
- lock screen shows the standard device-owner line
  ("This device belongs to your organization")

Knox Enrollment Service on this device: 2.3.12 (code 231200100, targetSdk 35),
`/system/app/UniversalMDMClient/UniversalMDMClient.apk`
sha256 `2bbaa1a2b38a612c8e60b1933a55f7e5c90682c1d6db47878e9024dca4ca593a`.
Decompiled (jadx 1.5.5): no `adb_enabled` / `ADB_ENABLED` literals - KES does
not turn ADB off directly. The "factory reset required" screen
(`setupwizard.DeviceResetActivity`) is started from
`EnrollmentActivity.onActivityResult(requestCode=2, resultCode=0)` on SDK>=33,
i.e. after a cancelled Android Enterprise provisioning - this is the path the
activity-less v1/v2 QRs walked into.

## Smart Switch on fully managed device (v5, 2027-01-02)

On a fully managed (Device Owner) Samsung device Smart Switch is blocked by
default since app version 3.7.05.8 and shows "Security policy restricts use of
Smart Switch". Samsung's documented workaround is the app's managed
configuration `Allow SmartSwitch Run` (`allow_run=true` on package
`com.sec.android.easyMover`); on Android 9+ it is applied from user 0 (DO).

v5 adds to `apply()`:

- `setApplicationRestrictions(cn, "com.sec.android.easyMover", Bundle{allow_run=true})`
- `setBackupServiceEnabled(cn, true)`

Verified on SM-S931B 2027-01-02 via `adb install -r s25-dpc.apk` (versionCode 5):

- `MY_PACKAGE_REPLACED` delivered to `BootReceiver` -> `apply()` ran,
  logcat `MyDPC`: `allow smart switch set`, `backup service enabled`
- Smart Switch 3.7.74.10 (`com.sec.android.easyMover/.ui.launch.LauncherActivity`)
  launches to the normal "Przesyłanie Twoich danych" screen (wyślij/odbierz),
  no security-policy dialog.

## Warning - do not remove overlay packages

Uninstalling `com.samsung.android.smartface.overlay` (an RRO overlay in
/system_ext/overlay) removes its idmap from /data/resource-cache and zygote
aborts on every fork:

```
JNI FatalError called: (zygote) Failed open(/data/resource-cache/system_ext@overlay@smartfaceservice_overlay.apk@idmap, 0): No such file or directory
```

No new app process can start (Settings, Gallery and other apps just don't open).
Fix: `pm install-existing --user 0 com.samsung.android.smartface.overlay` then
restart the device (idmap2d regenerates the idmap at boot). The whole debloat
list below was restored this way after the incident (2027-01-01).

## Debloat (pm uninstall --user 0, reversible with pm install-existing <pkg>)

Safe list = `debloat/samsung_removed.txt` minus `com.samsung.android.smartface.overlay`.

- Samsung/Knox: 68 removed - `debloat/samsung_removed.txt`
- Samsung protected (Failure [DELETE_FAILED_INTERNAL_ERROR] or
  "Failed to uninstall a package"): 14 - `debloat/samsung_blocked.txt`
  (themeCenter, sharelive, smartcapture, callbgprovider, mdx,
  knox.er, knox.kfbp, knox.knnr, knox.app.networkfilter, knox.containercore,
  knox.sandbox, knox.vpn.proxyhandler, kgclient, fmm; also blocked: klmsagent,
  app.routines)
- Google: 25 removed - `debloat/google_removed.txt`

## Build

- JDK 21: `javac -source 8 -target 8 -bootclasspath android-34/android.jar`
  for AdminReceiver, GetProvisioningModeActivity,
  AdminPolicyComplianceActivity, KeepAliveService, BootReceiver
- `d8` (build-tools 34.0.0), `--min-api 34`
- `aapt2 compile --dir res`, `aapt2 link`, `jar u` classes.dex, `zipalign`, `apksigner`
- MainActivity/ClearOwner are not compiled (d8 crashes on MainActivity$1)

## QR payload used

```json
{"android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME":"com.tadeusz.mydpc/com.tadeusz.mydpc.AdminReceiver","android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_CHECKSUM":"BcBTDRToWsnl1ZlvCS7akHeIIv-ez6bbjrElJs_STjA=","android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION":"https://raw.githubusercontent.com/Sasni/s25-ayb4-dpc/main/s25-dpc.apk","android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED":true,"android.app.extra.PROVISIONING_SKIP_ENCRYPTION":true}
```

The working QR used a commit-pinned raw URL (raw.githubusercontent.com cache on
`main` lagged behind the push by several minutes).