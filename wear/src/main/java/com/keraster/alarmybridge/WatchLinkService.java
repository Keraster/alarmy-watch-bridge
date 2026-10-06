package com.keraster.alarmybridge;

import android.content.Intent;
import com.google.android.gms.wearable.*;
import java.nio.charset.StandardCharsets;

public class WatchLinkService extends WearableListenerService {
    @Override public void onMessageReceived(MessageEvent e) {
        if (!Link.STATE.equals(e.getPath()) && !Link.TEST.equals(e.getPath())) return;
        if (!Link.prefs(this).getBoolean("enabled", false)) {
            Link.send(this, Link.ACK, "открой приложение на часах и включи приём"); return;
        }
        String payload = new String(e.getData(), StandardCharsets.UTF_8);
        if (BuzzService.instance != null) {
            BuzzService.instance.receive(e.getPath(), payload); return;
        }
        try { startForegroundService(new Intent(this, BuzzService.class).setAction(e.getPath()).putExtra("payload", payload)); }
        catch (RuntimeException ex) {
            Link.error(this, "Открой приложение и включи приём: " + ex.getClass().getSimpleName());
            Link.send(this, Link.ACK, "приём остановлен системой — открой приложение часов");
        }
    }
    @Override public void onPeerConnected(Node peer) { Link.send(this, Link.QUERY, ""); }
}
