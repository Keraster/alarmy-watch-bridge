package com.keraster.alarmybridge;

import com.google.android.gms.wearable.*;
import java.nio.charset.StandardCharsets;

public class PhoneLinkService extends WearableListenerService {
    @Override public void onMessageReceived(MessageEvent e) {
        if (Link.QUERY.equals(e.getPath())) {
            if (AlarmListener.instance != null) AlarmListener.instance.refresh();
        } else if (Link.ACK.equals(e.getPath())) {
            Link.prefs(this).edit().putString("ack", new String(e.getData(), StandardCharsets.UTF_8))
                .putLong("ackAt", System.currentTimeMillis()).apply();
        }
    }
}
