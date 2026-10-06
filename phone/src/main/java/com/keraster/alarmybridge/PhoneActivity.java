package com.keraster.alarmybridge;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import java.text.DateFormat;
import java.util.Date;

public class PhoneActivity extends Activity {
    private TextView status;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() { public void run() { update(); h.postDelayed(this, 1000); } };
    @Override public void onCreate(Bundle b) {
        super.onCreate(b); var box = Ui.page(this, false);
        Ui.text(this, box, "ALARMY / WATCH", 14);
        Ui.text(this, box, "Проснуться.\nДойти. Выключить.", 30);
        Ui.text(this, box, "Часы повторяют вибрацию, пока будильник Alarmy не выключен на телефоне.", 17);
        status = Ui.text(this, box, "", 15);
        Ui.button(this, box, "1. Доступ к уведомлениям", v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        Ui.button(this, box, "2. Разрешить фоновую работу", v -> {
            try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))); }
            catch (ActivityNotFoundException e) { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
        });
        Ui.button(this, box, "3. Запомнить последний сигнал Alarmy", v -> learn());
        Ui.text(this, box, "Для обучения запусти пробный будильник Alarmy, затем вернись сюда во время звонка или сразу после отключения. Запоминаются только канал и номер уведомления.", 14);
        Ui.button(this, box, "Проверить часы · 10 секунд", v -> Link.send(this, Link.TEST, "10"));
        Ui.button(this, box, "Включить / выключить связь с Alarmy", v -> {
            var p = Link.prefs(this); p.edit().putBoolean("enabled", !p.getBoolean("enabled", true)).apply();
            if (AlarmListener.instance != null) AlarmListener.instance.refresh(); update();
        });
    }
    private void learn() {
        var p = Link.prefs(this); String channel = p.getString("candidateChannel", null);
        if (channel == null || System.currentTimeMillis() - p.getLong("candidateAt", 0) > 300000) {
            new AlertDialog.Builder(this).setMessage("Сначала запусти пробный будильник Alarmy. За последние 5 минут уведомление не получено.").setPositiveButton("Понятно", null).show(); return;
        }
        int id = p.getInt("candidateId", -1);
        new AlertDialog.Builder(this).setTitle("Это был звонящий будильник?")
            .setMessage("Канал: " + channel + "\nНомер: " + id + "\n\nПодтверди, если последним сигналом Alarmy был именно звонок будильника.")
            .setPositiveButton("Да, запомнить", (d,w) -> {
                p.edit().putString("channel", channel).putInt("id", id).putBoolean("enabled", true).apply();
                if (AlarmListener.instance != null) AlarmListener.instance.refresh(); update();
            }).setNegativeButton("Отмена", null).show();
    }
    private void update() {
        var p = Link.prefs(this);
        boolean battery = getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
        status.setText("Уведомления: " + (AlarmListener.instance != null ? "подключены" : "нет доступа / переподключение")
            + "\nФоновая работа: " + (battery ? "разрешена" : "нужна настройка")
            + "\nОбучение: " + (p.contains("channel") ? p.getString("channel", "") + " / " + p.getInt("id", -1) : "нужен пробный будильник")
            + "\nСвязь с Alarmy: " + (p.getBoolean("enabled", true) ? "включена" : "выключена")
            + "\nБудильник: " + (p.getBoolean("active", false) ? "ЗВОНИТ" : "ожидание")
            + "\nЧасы: " + p.getString("ack", "пока нет подтверждения")
            + (p.contains("ackAt") ? " · " + DateFormat.getTimeInstance().format(new Date(p.getLong("ackAt", 0))) : "")
            + (p.contains("error") ? "\nПоследняя ошибка: " + p.getString("error", "") : ""));
    }
    @Override public void onResume() { super.onResume(); h.post(ticker); if (AlarmListener.instance != null) AlarmListener.instance.refresh(); }
    @Override public void onPause() { h.removeCallbacks(ticker); super.onPause(); }
}
