package com.volumeboost;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout root;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("boost", MODE_PRIVATE);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 96, 48, 48);
        slider("Volume boost +", "volume", 250, 100);
        slider("Bass boost ", "bass", 100, 0);
        slider("Virtualizer ", "virt", 100, 0);
        CheckBox sp = new CheckBox(this);
        sp.setText("Spotify mode");
        sp.setChecked(prefs.getBoolean("spotify", false));
        sp.setOnCheckedChangeListener((v, on) -> {
            prefs.edit().putBoolean("spotify", on).apply();
            if (prefs.getBoolean("on", false))
                startForegroundService(new Intent(this, BoostService.class));
        });
        root.addView(sp);
        button("Start / Apply", () -> {
            if (Build.VERSION.SDK_INT >= 33)
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
            prefs.edit().putBoolean("on", true).apply();
            startForegroundService(new Intent(this, BoostService.class));
        });
        button("Stop", () -> {
            prefs.edit().putBoolean("on", false).apply();
            stopService(new Intent(this, BoostService.class));
        });
        setContentView(root);
        askBattery();
    }

    private void askBattery() {
        PowerManager pm = getSystemService(PowerManager.class);
        if (!pm.isIgnoringBatteryOptimizations(getPackageName()))
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
    }

    private void slider(String name, String key, int max, int def) {
        TextView t = new TextView(this);
        SeekBar s = new SeekBar(this);
        s.setMax(max);
        s.setProgress(prefs.getInt(key, def));
        t.setText(name + s.getProgress() + "%");
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar x, int v, boolean user) {
                t.setText(name + v + "%");
                prefs.edit().putInt(key, v).apply();
            }
            public void onStartTrackingTouch(SeekBar x) {}
            public void onStopTrackingTouch(SeekBar x) {
                if (prefs.getBoolean("on", false))
                    startForegroundService(new Intent(MainActivity.this, BoostService.class));
            }
        });
        root.addView(t);
        root.addView(s);
    }

    private void button(String text, Runnable action) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setOnClickListener(v -> action.run());
        root.addView(btn);
    }
}
