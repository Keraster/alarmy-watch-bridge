package com.keraster.alarmybridge;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.TextView;

public class WatchActivity extends Activity {
    private TextView status;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() { public void run() { update(); h.postDelayed(this, 1000); } };
    @Override public void onCreate(Bundle b) {
        super.onCreate(b); var box = Ui.page(this, true);
        Ui.text(this, box, "Alarmy Bridge", 22); status = Ui.text(this, box, "", 16);
        Ui.button(this, box, "Включить приём", v -> enable());
        Ui.button(this, box, "Фоновая работа", v -> {
            try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))); }
            catch (ActivityNotFoundException e) { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
        });
        Ui.text(this, box, "Отключай будильник на телефоне. При потере связи вибрация продолжается. В ночном режиме должны быть разрешены будильники.", 14);
    }
    private void enable() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        Link.prefs(this).edit().putBoolean("enabled", true).apply();
        if (Link.prefs(this).getBoolean("active", false)) startForegroundService(new Intent(this, BuzzService.class));
        Link.send(this, Link.QUERY, "");
    }
    private void update() {
        var p = Link.prefs(this); boolean battery = getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
        status.setText((p.getBoolean("enabled", false) ? "Приём включён" : "Включи приём")
            + "\n" + (p.getBoolean("active", false) ? "Выключи Alarmy на телефоне" : "Жду будильник")
            + "\nФон: " + (battery ? "разрешён" : "нужна настройка")
            + (p.contains("receivedAt") ? "\nПоследний обмен: " + ((System.currentTimeMillis()-p.getLong("receivedAt", 0))/1000) + " с назад\nВ ожидании опрос отключён" : "\nНет сигнала телефона")
            + (p.contains("error") ? "\n" + p.getString("error", "") : ""));
    }
    @Override public void onResume() { super.onResume(); h.post(ticker); Link.send(this, Link.QUERY, ""); }
    @Override public void onPause() { h.removeCallbacks(ticker); super.onPause(); }
}
