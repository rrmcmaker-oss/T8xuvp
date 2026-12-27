package com.volumeboost;

import android.app.*;
import android.content.*;
import android.media.audiofx.*;
import android.os.IBinder;
import android.widget.Toast;

public class BoostService extends Service {
    private LoudnessEnhancer loud;
    private BassBoost bass;
    private Virtualizer virt;
    private int session, spotify;

    private final BroadcastReceiver sessions = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (!"com.spotify.music".equals(i.getStringExtra(AudioEffect.EXTRA_PACKAGE_NAME))) return;
            int s = i.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, 0);
            if (AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION.equals(i.getAction())) spotify = s;
            else if (s == spotify) spotify = 0;
            apply();
        }
    };

    @Override public void onCreate() {
        IntentFilter f = new IntentFilter(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION);
        f.addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION);
        if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(sessions, f, RECEIVER_EXPORTED);
        else registerReceiver(sessions, f);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("boost", "Volume Boost",
                NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        startForeground(1, new Notification.Builder(this, "boost")
                .setContentTitle("Volume Boost is on")
                .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setContentIntent(open).build());
        apply();
        return START_STICKY;
    }

    private void apply() {
        SharedPreferences p = getSharedPreferences("boost", MODE_PRIVATE);
        int target = p.getBoolean("spotify", false) ? spotify : 0;
        if (target != session) { release(); session = target; }
        // slider 0-250 maps to 0-6000 millibels (up to +60 dB into the enhancer)
        int gain = p.getInt("volume", 100) * 24;
        try {
            if (loud == null) loud = new LoudnessEnhancer(session);
            loud.setTargetGain(gain);
            loud.setEnabled(true);
            Toast.makeText(this, "Boost " + gain / 100f + " dB, on=" + loud.getEnabled()
                    + ", control=" + loud.hasControl() + ", session=" + session,
                    Toast.LENGTH_LONG).show();
        } catch (RuntimeException e) { fail("Volume boost"); }
        try {
            if (bass == null) bass = new BassBoost(0, session);
            int b = p.getInt("bass", 0);
            bass.setStrength((short) (b * 10));
            bass.setEnabled(b > 0);
        } catch (RuntimeException e) { fail("Bass boost"); }
        try {
            if (virt == null) virt = new Virtualizer(0, session);
            int v = p.getInt("virt", 0);
            virt.setStrength((short) (v * 10));
            virt.setEnabled(v > 0);
        } catch (RuntimeException e) { fail("Virtualizer"); }
    }

    private void fail(String what) {
        Toast.makeText(this, what + " not supported on this phone", Toast.LENGTH_LONG).show();
    }

    @Override public void onDestroy() {
        unregisterReceiver(sessions);
        release();
    }

    private void release() {
        if (loud != null) loud.release();
        if (bass != null) bass.release();
        if (virt != null) virt.release();
        loud = null;
        bass = null;
        virt = null;
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
