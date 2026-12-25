# Quick Phone Settings

A lightweight, full-screen Android settings profile dashboard built in native Java (`com.quickphonesettings`) for quick one-tap access to display, audio, connectivity, battery, location, and TCL NXTPAPER settings.

## Features
- **Master Profile Toggle:** Turn your saved settings profile ON or OFF at any time; closing the app automatically restores your previous system settings baseline.
- **10 Quick Controls & Option Cards:**
  1. **Screen brightness** (direct slider)
  2. **Bluetooth** (paired devices, discoverable mode, disable)
  3. **Notifications** (allow all, priority/DND, mute)
  4. **Battery** (standard, Battery Saver, Extreme Saver)
  5. **Display** (standard refresh/timeout, eye comfort, high contrast)
  6. **Sounds & vibration** (ringtone & notification volume sliders)
  7. **Notifications on lock screen** (show all, hide sensitive, hide all)
  8. **Location** (high accuracy, device sensors only, off)
  9. **Location scanning** (Wi-Fi & Bluetooth scanning, Wi-Fi only, off)
  10. **NXTPAPER mode** (Max Ink Mode, Ink Paper Mode, Color Paper Mode)
- **Auto-Sync Toggles:** Selecting an option inside any pop-up card automatically activates that row's toggle switch.

## Installation & Permissions
1. Download `app-debug.apk` from the **Releases** or **Actions** tab and install it on your Android device.
2. Open the app and tap the top permission banner to enable **Allow modify system settings** (`WRITE_SETTINGS`).
3. *(Optional — unlocks Battery Saver, Lock Screen Notifications, Location & Scanning)* Grant `WRITE_SECURE_SETTINGS` once via ADB:
   ```bash
   pm grant com.quickphonesettings android.permission.WRITE_SECURE_SETTINGS
   ```
