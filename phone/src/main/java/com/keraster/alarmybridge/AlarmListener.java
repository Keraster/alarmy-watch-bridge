package com.keraster.alarmybridge;

import android.app.Notification;
import android.os.*;
import android.service.notification.*;
import org.json.JSONObject;

public class AlarmListener extends NotificationListenerService {
    public static volatile AlarmListener instance;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock lock;
    private long removalGraceUntil;
    private boolean forceReply;
    private final Runnable reconcile = () -> publish();
    @Override public void onListenerConnected() {
        cleanup();
        instance = this;
        lock = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AlarmyBridge:phone");
        refresh();
    }
    @Override public void onListenerDisconnected() { cleanup(); }
    @Override public void onDestroy() { cleanup(); super.onDestroy(); }
    private void cleanup() {
        instance = null; handler.removeCallbacksAndMessages(null);
        if (lock != null && lock.isHeld()) lock.release();
    }
    @Override public void onNotificationPosted(StatusBarNotification n) {
        if (!AlarmRule.PACKAGE.equals(n.getPackageName())) return;
        remember(n); handler.removeCallbacks(reconcile); handler.post(reconcile);
    }
    @Override public void onNotificationRemoved(StatusBarNotification n) {
        if (!AlarmRule.PACKAGE.equals(n.getPackageName())) return;
        removalGraceUntil = SystemClock.elapsedRealtime() + 900;
        // Replacement during missions can remove/repost the same notification.
        handler.removeCallbacks(reconcile); handler.postDelayed(reconcile, 900);
    }
    private void remember(StatusBarNotification n) {
        if ((n.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        Link.prefs(this).edit().putString("candidateChannel", n.getNotification().getChannelId())
            .putInt("candidateId", n.getId()).putLong("candidateAt", System.currentTimeMillis()).apply();
    }
    public void refresh() { handler.post(() -> { forceReply = true; publish(); }); }
    public void publish() {
        if (instance != this) return;
        try {
            var p = Link.prefs(this); boolean active = false;
            var notifications = getActiveNotifications();
            if (notifications == null) return; // Unknown is not a dismissal.
            for (var n : notifications) {
                if (AlarmRule.PACKAGE.equals(n.getPackageName())) remember(n);
                active |= p.getBoolean("enabled", true) && AlarmRule.matches(n.getPackageName(),
                    n.getNotification().getChannelId(), n.getId(),
                    (n.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0,
                    p.getString("channel", null), p.getInt("id", -1));
            }
            // Queries must observe the same replacement grace period.
            if (!active && p.getBoolean("enabled", true) && p.getBoolean("active", false)
                    && SystemClock.elapsedRealtime() < removalGraceUntil) return;
            if (active && lock != null && !lock.isHeld()) lock.acquire();
            if (!active && lock != null && lock.isHeld()) lock.release();
            boolean changed = active != p.getBoolean("active", false);
            if (!changed && !forceReply) return;
            forceReply = false;
            long rev = p.getLong("revision", 0) + 1;
            p.edit().putLong("revision", rev).putBoolean("active", active).commit();
            String payload = new JSONObject().put("revision", rev).put("active", active).toString();
            Link.saveState(this, payload);
            Link.send(this, Link.STATE, payload);
        } catch (Exception e) { Link.error(this, e.toString()); }
    }
}
