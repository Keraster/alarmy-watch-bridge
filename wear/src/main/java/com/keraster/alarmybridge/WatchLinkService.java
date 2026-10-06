package com.keraster.alarmybridge;

import android.content.Intent;
import com.google.android.gms.wearable.*;
import java.nio.charset.StandardCharsets;

public class WatchLinkService extends WearableListenerService {
    @Override public void onMessageReceived(MessageEvent e) {
        if (!Link.STATE.equals(e.getPath()) && !Link.TEST.equals(e.getPath())) return;
        deliver(e.getPath(), new String(e.getData(), StandardCharsets.UTF_8));
    }
    @Override public void onDataChanged(DataEventBuffer events) {
        for (DataEvent event : events) {
            if (event.getType() != DataEvent.TYPE_CHANGED) continue;
            var item = event.getDataItem();
            if (Link.STATE.equals(item.getUri().getPath()) && item.getData() != null)
                deliver(Link.STATE, new String(item.getData(), StandardCharsets.UTF_8));
        }
    }
    private void deliver(String path, String payload) {
        if (!Link.prefs(this).getBoolean("enabled", false)) {
            Link.send(this, Link.ACK, "открой приложение на часах и включи приём"); return;
        }
        if (BuzzService.instance != null) {
            BuzzService.instance.receive(path, payload); return;
        }
        try { startForegroundService(new Intent(this, BuzzService.class).setAction(path).putExtra("payload", payload)); }
        catch (RuntimeException ex) {
            Link.error(this, "Открой приложение и включи приём: " + ex.getClass().getSimpleName());
            Link.send(this, Link.ACK, "приём остановлен системой — открой приложение часов");
        }
    }
    @Override public void onPeerConnected(Node peer) { Link.send(this, Link.QUERY, ""); }
}
