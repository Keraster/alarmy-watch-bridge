package com.keraster.alarmybridge;
import android.content.*;
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (Link.prefs(c).getBoolean("enabled", false)) {
            try { c.startForegroundService(new Intent(c, BuzzService.class)); }
            catch (RuntimeException e) { Link.error(c, "После перезапуска открой Alarmy Bridge"); }
        }
    }
}
