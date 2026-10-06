package com.keraster.alarmybridge;

import android.content.*;

/** ADB-only diagnostics; absent from release and protected from ordinary apps by DUMP. */
public class DebugReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if ("com.keraster.alarmybridge.CALIBRATE".equals(i.getAction())) {
            String channel = i.getStringExtra("channel"); int id = i.getIntExtra("id", -1);
            if (channel == null || id < 0) return;
            Link.prefs(c).edit().putString("channel", channel).putInt("id", id).putBoolean("enabled", true).apply();
            if (AlarmListener.instance != null) AlarmListener.instance.refresh();
        } else if ("com.keraster.alarmybridge.TEST".equals(i.getAction())) {
            Link.send(c, Link.TEST, "10");
        }
    }
}
