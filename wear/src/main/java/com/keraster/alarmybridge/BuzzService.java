package com.keraster.alarmybridge;

import android.app.*;
import android.content.Intent;
import android.media.AudioAttributes;
import android.os.*;
import org.json.JSONObject;

public class BuzzService extends Service {
    public static volatile BuzzService instance;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Vibrator vibrator;
    private PowerManager.WakeLock wake;
    private boolean vibrating;
    private long testUntil;
    private int lastStartId;
    private final Runnable finishIdle = () -> {
        if (!vibrating) { instance = null; stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(lastStartId); }
    };
    private final Runnable tick = new Runnable() {
        public void run() {
            apply();
            if (vibrating) { Link.send(BuzzService.this, Link.QUERY, ""); h.postDelayed(this, 15000); }
        }
    };
    @Override public void onCreate() {
        super.onCreate(); instance = this;
        vibrator = getSystemService(Vibrator.class);
        wake = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AlarmyBridge:buzz");
        NotificationChannel channel = new NotificationChannel("bridge", "Связь с Alarmy", NotificationManager.IMPORTANCE_LOW);
        channel.setSound(null, null); channel.enableVibration(false);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
        startForeground(1, notification());
        Link.send(this, Link.QUERY, "");
    }
    private Notification notification() {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, WatchActivity.class), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, "bridge").setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Alarmy Bridge")
            .setContentText(Link.prefs(this).getBoolean("active", false) ? "Выключи будильник на телефоне" : "Проверка вибрации")
            .setContentIntent(open).setOngoing(true).setLocalOnly(true).build();
    }
    public void receive(String path, String payload) {
        Runnable command = () -> {
            h.removeCallbacks(finishIdle);
            try {
                if (Link.TEST.equals(path)) {
                    testUntil = SystemClock.elapsedRealtime() + 10000;
                    h.postDelayed(() -> {
                        apply();
                        Link.send(this, Link.ACK, vibrating ? "вибрация включена" : "готовы, ожидание");
                    }, 10050);
                } else if (Link.STATE.equals(path)) {
                    var j = new JSONObject(payload); long rev = j.getLong("revision"); var p = Link.prefs(this);
                    if (!AlarmRule.acceptRevision(p.getLong("revision", -1), rev)) { apply(); return; }
                    p.edit().putLong("revision", rev).putBoolean("active", j.getBoolean("active"))
                        .putLong("receivedAt", System.currentTimeMillis()).remove("error").commit();
                }
                apply();
                if (vibrating) getSystemService(NotificationManager.class).notify(1, notification());
                Link.send(this, Link.ACK, vibrating ? "вибрация включена" : "готовы, ожидание");
                android.util.Log.i("AlarmyBridge", "state active=" + Link.prefs(this).getBoolean("active", false) + " vibrating=" + vibrating);
            } catch (Exception e) { Link.error(this, e.toString()); apply(); }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) command.run(); else h.post(command);
    }
    private void apply() {
        boolean should = Link.prefs(this).getBoolean("active", false) || SystemClock.elapsedRealtime() < testUntil;
        h.removeCallbacks(finishIdle);
        if (!should) h.postDelayed(finishIdle, 250);
        if (should == vibrating) return;
        if (should) {
            if (!wake.isHeld()) wake.acquire();
            var attributes = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
            // A short gap makes each pulse perceptible. Repeats until the phone sends inactive.
            vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 850, 150}, 0), attributes);
        } else {
            vibrator.cancel(); if (wake.isHeld()) wake.release();
        }
        vibrating = should;
        h.removeCallbacks(tick);
        if (should) h.postDelayed(tick, 15000);
    }
    @Override public int onStartCommand(Intent i, int flags, int id) {
        instance = this;
        startForeground(1, notification());
        lastStartId = id;
        if (i != null && i.getAction() != null) receive(i.getAction(), i.getStringExtra("payload"));
        else apply();
        return START_STICKY;
    }
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onDestroy() {
        instance = null; h.removeCallbacksAndMessages(null); vibrator.cancel();
        if (wake.isHeld()) wake.release(); super.onDestroy();
    }
}
