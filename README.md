# s25-ayb4-dpc

Minimal device-owner provisioning DPC for the Galaxy S25 SM-S931B
(S931BXXU1AYB4) servicing flow. Replaces the TSM PRO provisioning APK in the
provisioning QR with our own component.

- Package: `com.tadeusz.mydpc`
- Device admin receiver: `com.tadeusz.mydpc/com.tadeusz.mydpc.AdminReceiver`
- APK: `s25-dpc.apk` (12764 bytes)
- SHA-256: `91f07f49c94be9b5cf89a7d19c36e78adf96181ec2813a8025fc3ff3ed9c8b18`
- Provisioning QR checksum (base64url): `kfB_SclL6bXPiafRnDbnit-WGB7CgTqAJfw_8-2cixg=`
- Signing cert SHA-256: `4f30aedc8a1925fa6d29905d15d2717e6592d536932cf18c810a321193d57fb2`

## What it does

- `onEnabled` / `onProfileProvisioningComplete`: sets `adb_enabled=1`,
  `development_settings_enabled=1`, `stay_on_while_plugged_in=7` through
  `DevicePolicyManager.setGlobalSetting` (device owner is allowed to set these).
- Tries `DevicePolicyManager.setApplicationHidden` on
  `com.sec.enterprise.knox.cloudmdm.smdms` and `com.samsung.android.mdm`
  (errors are logged, not fatal).

Log tag: `MyDPC`.

## Build

- JDK 21: `javac -source 8 -target 8 -bootclasspath android-34/android.jar`
- `d8` (build-tools 34.0.0), `--min-api 34`
- `aapt2 compile --dir res`, `aapt2 link`, `jar u` classes.dex, `zipalign`, `apksigner`
- Only `AdminReceiver.java` goes into the dex; `MainActivity`/`ClearOwner` are not compiled.

## QR payload used

```json
{"android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME":"com.tadeusz.mydpc/com.tadeusz.mydpc.AdminReceiver","android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_CHECKSUM":"kfB_SclL6bXPiafRnDbnit-WGB7CgTqAJfw_8-2cixg=","android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION":"https://raw.githubusercontent.com/Sasni/s25-ayb4-dpc/main/s25-dpc.apk","android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED":true,"android.app.extra.PROVISIONING_SKIP_ENCRYPTION":true}
```