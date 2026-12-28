package com.shi001.poleposition;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

public class StudyNotificationService extends Service {
    private static final String CHANNEL = "study_timer_ongoing";
    static final int NOTIFICATION_ID = 2;
    static final String PREFS = "study_notification";
    static final String ACTIVE = "active";
    private static final String TITLE = "title";
    private static final String BREAK = "break";
    private static final String STARTED_AT = "started_at";

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationChannel channel = new NotificationChannel(
                CHANNEL, "Çalışma sayacı", NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Sayaç çalışırken görünen sabit bildirim");
        channel.setShowBadge(false);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (intent != null && "stop".equals(intent.getAction())) {
            prefs.edit().putBoolean(ACTIVE, false).apply();
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return START_NOT_STICKY;
        }

        if (intent != null) {
            String title = intent.getStringExtra("ders");
            long kalan = intent.getLongExtra("kalan_ms", 0L);
            boolean duraklatildi = intent.getBooleanExtra("duraklatildi", false);
            prefs.edit()
                    .putBoolean(ACTIVE, true)
                    .putString(TITLE, title == null || title.trim().isEmpty() ? "Çalışma" : title)
                    .putBoolean(BREAK, intent.getBooleanExtra("mola", false))
                    .putBoolean("duraklatildi", duraklatildi)
                    // süreli sayaçta: çalışırken bitiş anı, duraklamışken kalan süre
                    .putLong("bitis", !duraklatildi && kalan > 0 ? System.currentTimeMillis() + kalan : 0L)
                    .putLong("kalan", duraklatildi ? kalan : 0L)
                    .putString("bitis_baslik", intent.getStringExtra("bitis_baslik"))
                    .putBoolean("sesli", intent.getBooleanExtra("sesli", true))
                    .apply();
            // sayaç yeniden çalışıyorsa eski "Rahatsız Etme açıktı" bilgisi geçersizdir
            if (!duraklatildi) prefs.edit().remove("sessizdi").apply();
        } else if (!prefs.getBoolean(ACTIVE, false)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        Notification notification = buildNotification(this);
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
        return START_STICKY;
    }

    static void kapat(Context c) {
        c.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(ACTIVE, false).apply();
        c.stopService(new Intent(c, StudyNotificationService.class));
    }

    static Notification buildNotification(Context c) {
        SharedPreferences prefs = c.getSharedPreferences(PREFS, MODE_PRIVATE);
        boolean isBreak = prefs.getBoolean(BREAK, false);
        boolean duraklatildi = prefs.getBoolean("duraklatildi", false);
        Intent launch = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        PendingIntent contentIntent = launch == null ? null : PendingIntent.getActivity(
                c, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String heading = duraklatildi ? "Duraklatıldı" : isBreak ? "Mola devam ediyor" : "Çalışma devam ediyor";
        String detail = isBreak ? "Mola" : prefs.getString(TITLE, "Çalışma");
        Notification.Builder builder = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.notification_timer)
                .setContentTitle(heading)
                .setContentText(detail)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setPriority(Notification.PRIORITY_LOW)
                .addAction(duraklatildi ? dugme(c, "devam", "Devam", 11) : dugme(c, "duraklat", "Duraklat", 10))
                .addAction(dugme(c, "bitir", "Bitir", 12));
        if (contentIntent != null) builder.setContentIntent(contentIntent);
        return builder.build();
    }

    private static Notification.Action dugme(Context c, String komut, String yazi, int kod) {
        Intent i = new Intent(c, Komut.class).setAction(komut);
        PendingIntent p = PendingIntent.getBroadcast(c, kod, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder(null, yazi, p).build();
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
