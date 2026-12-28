package com.shi001.poleposition;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

// Bildirimdeki Duraklat / Devam / Bitir. Basılan an kuyruğa yazılır, süreyi sayfa hesaplar.
// Sayfa kapalıysa komut bekler ve uygulama açılınca basıldığı ana göre uygulanır.
public class Komut extends BroadcastReceiver {
    private static final Object KILIT = new Object();

    @Override
    public void onReceive(Context c, Intent i) {
        String komut = i.getAction();
        if (komut == null) return;
        SharedPreferences p = c.getSharedPreferences(StudyNotificationService.PREFS, Context.MODE_PRIVATE);
        if (!p.getBoolean(StudyNotificationService.ACTIVE, false)) return;
        long simdi = System.currentTimeMillis();
        synchronized (KILIT) {
            p.edit().putString("kuyruk", p.getString("kuyruk", "") + komut + ":" + simdi + ";").commit();
        }

        boolean duraklatildi = p.getBoolean("duraklatildi", false);
        String baslik = p.getString("bitis_baslik", "Süre bitti");
        boolean sesli = p.getBoolean("sesli", true);
        SharedPreferences sessiz = c.getSharedPreferences("pp", Context.MODE_PRIVATE);

        // Alarm ve Rahatsız Etme sayfa beklenmeden burada ayarlanır
        if (komut.equals("duraklat") && !duraklatildi) {
            long bitis = p.getLong("bitis", 0L);
            Alarm.kur(c, 0, "", sesli);
            p.edit().putBoolean("duraklatildi", true).putLong("bitis", 0L)
                    .putLong("kalan", bitis > 0 ? Math.max(0L, bitis - simdi) : 0L)
                    .putBoolean("sessizdi", sessiz.getBoolean("sessiz", false)).apply();
            Sessiz.ayarla(c, false);
        } else if (komut.equals("devam") && duraklatildi) {
            long kalan = p.getLong("kalan", 0L);
            if (kalan > 0) Alarm.kur(c, simdi + kalan, baslik, sesli);
            p.edit().putBoolean("duraklatildi", false).putLong("kalan", 0L)
                    .putLong("bitis", kalan > 0 ? simdi + kalan : 0L).apply();
            if (p.getBoolean("sessizdi", false)) Sessiz.ayarla(c, true);
        } else if (komut.equals("bitir")) {
            Alarm.kur(c, 0, "", sesli);
            Sessiz.ayarla(c, false);
            StudyNotificationService.kapat(c);
            MainActivity.komutHaberi();
            return;
        }
        c.getSystemService(NotificationManager.class).notify(
                StudyNotificationService.NOTIFICATION_ID, StudyNotificationService.buildNotification(c));
        MainActivity.komutHaberi();
    }

    static String al(Context c) {
        SharedPreferences p = c.getSharedPreferences(StudyNotificationService.PREFS, Context.MODE_PRIVATE);
        synchronized (KILIT) {
            String k = p.getString("kuyruk", "");
            if (!k.isEmpty()) p.edit().remove("kuyruk").commit();
            return k;
        }
    }
}
