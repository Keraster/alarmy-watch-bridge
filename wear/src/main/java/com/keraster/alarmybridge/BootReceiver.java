package com.keraster.alarmybridge;
import android.content.*;
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())) return;
        if (Link.prefs(c).getBoolean("enabled", false)) {
            try {
                if (Link.prefs(c).getBoolean("active", false)) c.startForegroundService(new Intent(c, BuzzService.class));
                Link.send(c, Link.QUERY, "");
            }
            catch (RuntimeException e) { Link.error(c, "После перезапуска открой Alarmy Bridge"); }
        }
    }
}
