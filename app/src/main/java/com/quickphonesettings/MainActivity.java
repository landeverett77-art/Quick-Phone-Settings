package com.quickphonesettings;

import android.Manifest;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.google.android.material.materialswitch.MaterialSwitch;

public class MainActivity extends AppCompatActivity {
    private SharedPreferences prefs;
    private MaterialSwitch[] switches = new MaterialSwitch[10];
    private MaterialSwitch masterSwitch;
    private TextView permBanner;
    private boolean syncing;

    private static final String[] LABELS = {
            "Adaptive brightness", "Bluetooth", "Pop-up notifications", "Battery saver", "Auto-rotate",
            "Vibrate mode", "Lock screen notifications", "Location",
            "Wi-Fi and Bluetooth scanning", "NXTPAPER mode"
    };
    private final TextView[] names = new TextView[10];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("qps_profile", Context.MODE_PRIVATE);
        captureSystemBaseline();
        getWindow().setStatusBarColor(Color.parseColor("#0D1117"));
        getWindow().setNavigationBarColor(Color.parseColor("#0D1117"));
        setContentView(buildFullScreenUi());
        wireActions();
        refreshPermissionBanner();
        refreshRows();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissionBanner();
        refreshRows();
    }

    private boolean hasSecure() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_SECURE_SETTINGS)
                == PackageManager.PERMISSION_GRANTED;
    }

    // null means the row's switch can work
    private String blockedReason(int i) {
        if (i == 9) return "Change in Settings";
        if (i == 1) return canControlBluetooth() ? null : "Change in Settings";
        if (i == 5) return null;
        if (i == 0 || i == 4) return Settings.System.canWrite(this) ? null : "Needs permission";
        return hasSecure() ? null : "Needs permission";
    }

    private void refreshRows() {
        for (int i = 0; i < LABELS.length; i++) {
            String why = blockedReason(i);
            names[i].setText(why == null ? LABELS[i] : LABELS[i] + "\n" + why);
            switches[i].setEnabled(why == null);
            switches[i].setAlpha(why == null ? 1f : 0.4f);
        }
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private GradientDrawable createPillBackground(int fillColor, int strokeColor) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fillColor);
        gd.setStroke(dp(1), strokeColor);
        gd.setCornerRadius(dp(50));
        return gd;
    }

    private MaterialSwitch createStyledSwitch() {
        MaterialSwitch sw = new MaterialSwitch(this);
        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{-android.R.attr.state_checked}
        };
        sw.setTrackTintList(new ColorStateList(states, new int[]{
                Color.parseColor("#00B4FF"), Color.parseColor("#21262D")}));
        sw.setThumbTintList(new ColorStateList(states, new int[]{
                Color.parseColor("#F0F6FC"), Color.parseColor("#8B949E")}));
        return sw;
    }

    private View buildFullScreenUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0D1117"));
        root.setPadding(dp(16), dp(14), dp(16), dp(14));

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(10));

        TextView title = new TextView(this);
        title.setText("Phone Settings Profile");
        title.setTextColor(Color.parseColor("#F0F6FC"));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(title, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        masterSwitch = createStyledSwitch();
        header.addView(masterSwitch);

        TextView closeBtn = new TextView(this);
        closeBtn.setText("✕");
        closeBtn.setTextColor(Color.parseColor("#00B4FF"));
        closeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setBackground(createPillBackground(Color.parseColor("#161B22"), Color.parseColor("#388BFD")));
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(dp(34), dp(34));
        closeLp.setMarginStart(dp(10));
        closeBtn.setOnClickListener(v -> finishAndRemoveTask());
        header.addView(closeBtn, closeLp);
        root.addView(header);

        TextView hint = new TextView(this);
        hint.setText("The top switch applies the rows you turn on.");
        hint.setTextColor(Color.parseColor("#8B949E"));
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        hint.setPadding(0, 0, 0, dp(10));
        root.addView(hint);

        // Permission banner
        permBanner = new TextView(this);
        permBanner.setTextColor(Color.parseColor("#58A6FF"));
        permBanner.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        permBanner.setGravity(Gravity.CENTER);
        permBanner.setPadding(dp(12), dp(8), dp(12), dp(8));
        permBanner.setBackground(createPillBackground(Color.parseColor("#161B22"), Color.parseColor("#388BFD")));
        LinearLayout.LayoutParams banLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        banLp.setMargins(0, 0, 0, dp(8));
        root.addView(permBanner, banLp);

        // Scrollable rows
        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        for (int i = 0; i < LABELS.length; i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(46));

            TextView pill = new TextView(this);
            pill.setText(LABELS[i]);
            pill.setTextColor(Color.parseColor("#E6EDF3"));
            pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            pill.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            pill.setPadding(0, dp(7), dp(14), dp(7));
            pill.setOnClickListener(v -> openOptionCard(idx));

            names[i] = pill;
            switches[i] = createStyledSwitch();
            row.addView(pill);
            row.addView(new Space(this), new LinearLayout.LayoutParams(0, 0, 1f));
            row.addView(switches[i]);
            list.addView(row);
        }

        scroll.addView(list);
        root.addView(scroll);
        return root;
    }

    private void wireActions() {
        boolean isMasterOn = prefs.getBoolean("master_profile_on", false);
        masterSwitch.setChecked(isMasterOn);

        for (int i = 0; i < switches.length; i++) {
            final int idx = i;
            switches[i].setChecked(isMasterOn && prefs.getBoolean("sw_" + idx, false));
            switches[i].setOnCheckedChangeListener((btn, checked) -> {
                if (syncing) return;
                prefs.edit().putBoolean("sw_" + idx, checked).apply();
                if (!masterSwitch.isChecked()) {
                    // Turning the master on applies every saved row
                    if (checked) masterSwitch.setChecked(true);
                    return;
                }
                applySystemSetting(idx, checked);
            });
        }

        masterSwitch.setOnCheckedChangeListener((btn, checked) -> {
            prefs.edit().putBoolean("master_profile_on", checked).apply();
            if (checked) captureSystemBaseline();
            for (int i = 0; i < switches.length; i++) {
                boolean target = checked && prefs.getBoolean("sw_" + i, false);
                syncing = true;
                switches[i].setChecked(target);
                syncing = false;
                if (target && blockedReason(i) == null) applySystemSetting(i, true);
            }
            if (!checked) revertToSystemSettingsManager();
        });
    }

    private void activateRowToggle(int index) {
        if (!masterSwitch.isChecked()) {
            masterSwitch.setChecked(true);
        }
        prefs.edit().putBoolean("sw_" + index, true).apply();
        switches[index].setChecked(true);
    }

    private void refreshPermissionBanner() {
        boolean canWriteSys = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.System.canWrite(this);
        boolean canWriteSec = ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_SECURE_SETTINGS)
                == PackageManager.PERMISSION_GRANTED;

        if (canWriteSys && canWriteSec) {
            permBanner.setVisibility(View.GONE);
            return;
        }
        permBanner.setVisibility(View.VISIBLE);
        permBanner.setText(!canWriteSys
                ? "Step 1: Tap here to allow Modify System Settings"
                : "Step 2: Run 'adb shell pm grant com.quickphonesettings android.permission.WRITE_SECURE_SETTINGS' (tap to copy)");
        permBanner.setOnClickListener(v -> {
            if (!canWriteSys && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            } else {
                ((android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE))
                        .setPrimaryClip(android.content.ClipData.newPlainText("adb command",
                                "adb shell pm grant com.quickphonesettings android.permission.WRITE_SECURE_SETTINGS"));
                Toast.makeText(this, "Command copied", Toast.LENGTH_SHORT).show();
            }
        });
    }


    // {row index, table (0=System, 1=Secure, 2=Global), key, value when on, value when off}
    private static final String[][] SETTINGS = {
            {"0", "0", "screen_brightness_mode", "1", "0"},          // adaptive brightness
            {"2", "2", "heads_up_notifications_enabled", "1", "0"},
            {"3", "2", "low_power", "1", "0"},                       // battery saver
            {"4", "0", "accelerometer_rotation", "1", "0"},          // auto-rotate
            {"6", "1", "lock_screen_show_notifications", "1", "0"},
            {"7", "1", "location_mode", "3", "0"},
            {"8", "2", "wifi_scan_always_enabled", "1", "0"},
            {"8", "2", "ble_scan_always_enabled", "1", "0"}
    };

    private String readSetting(String table, String key) {
        try {
            if (table.equals("0")) return Settings.System.getString(getContentResolver(), key);
            if (table.equals("1")) return Settings.Secure.getString(getContentResolver(), key);
            return Settings.Global.getString(getContentResolver(), key);
        } catch (SecurityException e) {
            return null;
        }
    }

    private boolean writeSetting(String table, String key, String value) {
        try {
            if (table.equals("0")) return Settings.System.putString(getContentResolver(), key, value);
            if (table.equals("1")) return Settings.Secure.putString(getContentResolver(), key, value);
            return Settings.Global.putString(getContentResolver(), key, value);
        } catch (SecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    private void captureSystemBaseline() {
        // Don't snapshot while the profile is off; capture when it's switched on
        if (!prefs.getBoolean("master_profile_on", false)) return;

        SharedPreferences.Editor ed = prefs.edit();
        for (String[] s : SETTINGS) {
            if (prefs.contains("base_" + s[2])) continue;
            String value = readSetting(s[1], s[2]);
            if (value != null) ed.putString("base_" + s[2], value);
        }
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (!prefs.contains("base_ringer")) ed.putInt("base_ringer", am.getRingerMode());
        BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
        if (!prefs.contains("base_bt") && bt != null && canControlBluetooth()) ed.putBoolean("base_bt", bt.isEnabled());
        ed.putBoolean("has_baseline", true).apply();
    }

    private boolean canControlBluetooth() {
        if (Build.VERSION.SDK_INT >= 33) return false;
        return Build.VERSION.SDK_INT < 31 || ContextCompat.checkSelfPermission(
                this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean setBluetooth(boolean on) {
        BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
        if (bt == null || !canControlBluetooth()) return false;
        return bt.isEnabled() == on || (on ? bt.enable() : bt.disable());
    }

    private boolean setRinger(int mode) {
        try {
            ((AudioManager) getSystemService(Context.AUDIO_SERVICE)).setRingerMode(mode);
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }

    private void applySystemSetting(int index, boolean on) {
        boolean ok = false;
        if (index == 1) {
            ok = prefs.contains("base_bt") && setBluetooth(on);
        } else if (index == 5) {
            ok = prefs.contains("base_ringer")
                    && setRinger(on ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_NORMAL);
        } else {
            for (String[] s : SETTINGS) {
                // Never change a setting that wasn't backed up
                if (Integer.parseInt(s[0]) == index && prefs.contains("base_" + s[2])) {
                    ok |= writeSetting(s[1], s[2], on ? s[3] : s[4]);
                }
            }
        }
        if (!ok) {
            Toast.makeText(this, LABELS[index] + ": not changed", Toast.LENGTH_SHORT).show();
        }
    }

    private void revertToSystemSettingsManager() {
        if (!prefs.getBoolean("has_baseline", false)) return;
        SharedPreferences.Editor ed = prefs.edit();
        boolean allRestored = true;
        for (String[] s : SETTINGS) {
            String value = prefs.getString("base_" + s[2], null);
            if (value == null) continue;
            if (writeSetting(s[1], s[2], value)) ed.remove("base_" + s[2]);
            else allRestored = false;
        }
        if (prefs.contains("base_ringer")) {
            if (setRinger(prefs.getInt("base_ringer", AudioManager.RINGER_MODE_NORMAL))) ed.remove("base_ringer");
            else allRestored = false;
        }
        if (prefs.contains("base_bt")) {
            if (setBluetooth(prefs.getBoolean("base_bt", false))) ed.remove("base_bt");
            else allRestored = false;
        }
        // Keep the snapshot if anything failed, so it can be retried
        if (allRestored) ed.putBoolean("has_baseline", false);
        else Toast.makeText(this, "Some settings were not restored", Toast.LENGTH_LONG).show();
        ed.apply();
    }

    private void openOptionCard(int index) {
        final String[] screens = {
                Settings.ACTION_DISPLAY_SETTINGS,
                Settings.ACTION_BLUETOOTH_SETTINGS,
                Settings.ACTION_SETTINGS,
                Settings.ACTION_BATTERY_SAVER_SETTINGS,
                Settings.ACTION_DISPLAY_SETTINGS,
                Settings.ACTION_SOUND_SETTINGS,
                Settings.ACTION_SETTINGS,
                Settings.ACTION_LOCATION_SOURCE_SETTINGS,
                Settings.ACTION_LOCATION_SOURCE_SETTINGS,
                Settings.ACTION_DISPLAY_SETTINGS
        };
        if (blockedReason(index) != null) {
            startActivity(new Intent(screens[index]));
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(LABELS[index])
                .setPositiveButton("On", (d, w) -> activateRowToggle(index))
                .setNegativeButton("Off", (d, w) -> {
                    prefs.edit().putBoolean("sw_" + index, false).apply();
                    switches[index].setChecked(false);
                })
                .setNeutralButton("Settings", (d, w) -> startActivity(new Intent(screens[index])))
                .show();
    }
}
