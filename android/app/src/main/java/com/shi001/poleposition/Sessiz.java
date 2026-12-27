package com.shi001.poleposition;

import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;

// Sayaç çalışırken Rahatsız Etme: yalnızca kendimiz açtıysak geri kapatırız, telefonun kendi ayarına dokunmayız
final class Sessiz {
    static void ayarla(Context c, boolean ac) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (!nm.isNotificationPolicyAccessGranted()) return;
        SharedPreferences p = c.getSharedPreferences("pp", Context.MODE_PRIVATE);
        if (ac) {
            if (nm.getCurrentInterruptionFilter() == NotificationManager.INTERRUPTION_FILTER_ALL) {
                p.edit().putBoolean("sessiz", true).apply();
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);
            }
        } else if (p.getBoolean("sessiz", false)) {
            p.edit().putBoolean("sessiz", false).apply();
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL);
        }
    }
}
