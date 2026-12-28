package com.shi001.poleposition;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// Ana ekran widget'ı: bugünkü toplam süre ve günlük hedef. Değerleri uygulama yazar.
public class Widget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] kimlikler) {
        for (int k : kimlikler) m.updateAppWidget(k, gorunum(c));
    }

    static void kaydet(Context c, String gun, long saniye, long hedef) {
        c.getSharedPreferences("pp", Context.MODE_PRIVATE).edit()
                .putString("gun", gun).putLong("saniye", saniye).putLong("hedef", hedef).apply();
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] k = m.getAppWidgetIds(new ComponentName(c, Widget.class));
        for (int i : k) m.updateAppWidget(i, gorunum(c));
    }

    static RemoteViews gorunum(Context c) {
        SharedPreferences p = c.getSharedPreferences("pp", Context.MODE_PRIVATE);
        // Sayfayla aynı kural: çalışma günü 04:00'te biter
        String bugun = new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(new Date(System.currentTimeMillis() - 4 * 3600 * 1000L));
        // Yeni günde uygulama henüz açılmadıysa sıfır gösterilir
        long sn = bugun.equals(p.getString("gun", "")) ? p.getLong("saniye", 0) : 0;
        long hedef = Math.max(60, p.getLong("hedef", 7 * 3600));
        long sa = sn / 3600, dk = (sn % 3600) / 60;
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setTextViewText(R.id.sure, sa > 0 ? sa + " sa " + dk + " dk" : dk + " dk");
        v.setTextViewText(R.id.alt, sn >= hedef ? "Hedef tamam" : "Hedef %" + (sn * 100 / hedef));
        v.setProgressBar(R.id.cubuk, 1000, (int) Math.min(1000, sn * 1000 / hedef), false);
        v.setOnClickPendingIntent(R.id.kok, Alarm.ac(c));
        return v;
    }
}
