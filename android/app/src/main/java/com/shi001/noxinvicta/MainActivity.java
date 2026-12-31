package com.shi001.noxinvicta;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.OutputStream;

public class MainActivity extends Activity {
    static final String ADRES = "https://shi001-star.github.io/nox-invicta/";
    static boolean onde;
    // Bildirim düğmeleri açık sayfaya haber versin diye; sayfa kapanınca boşalır
    private static MainActivity acik;
    WebView web;
    ValueCallback<Uri[]> dosyaCb;
    String bekleyenYedek;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        acik = this;
        web.setBackgroundColor(Color.parseColor("#08080a"));
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        web.addJavascriptInterface(new Kopru(), "Nox");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("shi001-star.github.io".equals(u.getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (dosyaCb != null) dosyaCb.onReceiveValue(null);
                dosyaCb = cb;
                try {
                    startActivityForResult(p.createIntent(), 1);
                } catch (Exception e) {
                    dosyaCb = null;
                    return false;
                }
                return true;
            }
        });
        if (b == null) web.loadUrl(ADRES); else web.restoreState(b);
        tamEkran();
    }

    @Override
    protected void onDestroy() {
        if (acik == this) acik = null;
        super.onDestroy();
    }

    static void komutHaberi() {
        if (acik != null) acik.jsCalistir("window.komutGeldi&&window.komutGeldi()");
    }

    @Override
    protected void onSaveInstanceState(Bundle o) {
        super.onSaveInstanceState(o);
        web.saveState(o);
    }

    @SuppressWarnings("deprecation")
    void tamEkran() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) tamEkran();
    }

    @Override
    protected void onResume() {
        super.onResume();
        onde = true;
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).cancel(Alarm.KIMLIK);
        web.onResume();
        tamEkran();
    }

    @Override
    protected void onPause() {
        onde = false;
        web.onPause();
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        // Sayfa kapatacak bir pencere bulursa "true" döner; yoksa uygulama arkaya alınır
        web.evaluateJavascript("!!(window.geriTusu&&window.geriTusu())", s -> {
            if (!"true".equals(s)) moveTaskToBack(true);
        });
    }

    private void baslat(Intent i) {
        try {
            startForegroundService(i);
        } catch (Exception e) {
            // Android 12+ arka planda yeni servis başlatmaya izin vermeyebilir
        }
    }

    void jsCalistir(String kod) {
        runOnUiThread(() -> web.evaluateJavascript(kod, null));
    }

    @Override
    protected void onActivityResult(int kod, int sonuc, Intent veri) {
        super.onActivityResult(kod, sonuc, veri);
        if (kod == 1 && dosyaCb != null) {
            dosyaCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(sonuc, veri));
            dosyaCb = null;
        } else if (kod == 2) {
            String icerik = bekleyenYedek;
            bekleyenYedek = null;
            if (sonuc != RESULT_OK || veri == null || veri.getData() == null || icerik == null) {
                jsCalistir("window.__yedekSonuc&&window.__yedekSonuc(false,'')");
                return;
            }
            Uri u = veri.getData();
            try {
                OutputStream o = getContentResolver().openOutputStream(u, "wt");
                o.write(icerik.getBytes("UTF-8"));
                o.close();
                String ad = "";
                Cursor c = getContentResolver().query(u, null, null, null, null);
                if (c != null) {
                    if (c.moveToFirst()) {
                        int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                        if (i >= 0) ad = c.getString(i);
                    }
                    c.close();
                }
                ad = ad == null ? "" : ad.replace("\\", "").replace("'", "");
                jsCalistir("window.__yedekSonuc&&window.__yedekSonuc(true,'" + ad + "')");
            } catch (Exception e) {
                jsCalistir("window.__yedekSonuc&&window.__yedekSonuc(false,'hata')");
            }
        }
    }

    class Kopru {
        // Sayaç bitiş alarmı: an (ms) 0 ise iptal
        @JavascriptInterface
        public void alarm(double an, String baslik, boolean sesli) {
            runOnUiThread(() -> {
                if (an > 0 && Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 3);
                }
                Alarm.kur(getApplicationContext(), (long) an, baslik, sesli);
            });
        }

        @JavascriptInterface
        public void calismaBildirimi(boolean aktif, String ders, boolean mola, double gecenMs) {
            runOnUiThread(() -> {
                if (!aktif) {
                    StudyNotificationService.kapat(getApplicationContext());
                    return;
                }
                if (Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 4);
                }
                Intent i = new Intent(MainActivity.this, StudyNotificationService.class);
                i.putExtra("ders", ders);
                i.putExtra("mola", mola);
                i.putExtra("gecen_ms", Math.max(0L, (long) gecenMs));
                baslat(i);
            });
        }

        // Duraklatılmış oturum da bildirimde kalır (Devam / Bitir)
        @JavascriptInterface
        public void bildirimDurumu(boolean aktif, boolean duraklatildi, String ders, boolean mola,
                                   double kalanMs, String bitisBaslik, boolean sesli) {
            runOnUiThread(() -> {
                if (!aktif) {
                    StudyNotificationService.kapat(getApplicationContext());
                    return;
                }
                if (Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 4);
                }
                Intent i = new Intent(MainActivity.this, StudyNotificationService.class);
                i.putExtra("ders", ders);
                i.putExtra("mola", mola);
                i.putExtra("duraklatildi", duraklatildi);
                i.putExtra("kalan_ms", Math.max(0L, (long) kalanMs));
                i.putExtra("bitis_baslik", bitisBaslik);
                i.putExtra("sesli", sesli);
                baslat(i);
            });
        }

        @JavascriptInterface
        public String komutlar() {
            return Komut.al(getApplicationContext());
        }

        // Haftalık yedek: İndirilenler/NoxInvicta klasörüne yazar, izin gerektirmez
        @JavascriptInterface
        public boolean otomatikYedek(String ad, String icerik) {
            return OtoYedek.yaz(getApplicationContext(), ad, icerik);
        }

        @JavascriptInterface
        public void kaydet(String ad, String icerik) {
            runOnUiThread(() -> {
                bekleyenYedek = icerik;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                i.putExtra(Intent.EXTRA_TITLE, ad);
                try {
                    startActivityForResult(i, 2);
                } catch (Exception e) {
                    bekleyenYedek = null;
                    jsCalistir("window.__yedekSonuc&&window.__yedekSonuc(false,'hata')");
                }
            });
        }

        @JavascriptInterface
        public void widget(String gun, double saniye, double hedef) {
            Widget.kaydet(getApplicationContext(), gun, (long) saniye, (long) hedef);
        }

        @JavascriptInterface
        public boolean rahatsizEtmeIzni() {
            return ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).isNotificationPolicyAccessGranted();
        }

        @JavascriptInterface
        public void rahatsizEtmeAyari() {
            runOnUiThread(() -> {
                try {
                    startActivity(new Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
                } catch (Exception e) { }
            });
        }

        @JavascriptInterface
        public void rahatsizEtme(boolean ac) {
            runOnUiThread(() -> Sessiz.ayarla(getApplicationContext(), ac));
        }

        // Döndürme tuşu: kilit kapalı olsa da ekranı gerçekten yataya alır (iki yana da döner)
        @JavascriptInterface
        public void yatayZorla() {
            runOnUiThread(() -> setRequestedOrientation(
                    android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE));
        }

        // Yalnız sayaç sayfasında yan çevrilebilir; telefonun döndürme kilidine uyar
        @JavascriptInterface
        public void yatay(boolean ac) {
            runOnUiThread(() -> setRequestedOrientation(ac
                    ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_USER
                    : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
        }

        @JavascriptInterface
        public void uyanik(boolean ac) {
            runOnUiThread(() -> {
                if (ac) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            });
        }
    }
}
