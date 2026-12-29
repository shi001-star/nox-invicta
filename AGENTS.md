# Nox Invicta: çalışma kuralları

YKS ders çalışma kronometresi. Sahibi bu depoda birden fazla yapay zekâ hesabıyla çalışıyor; aşağıdaki kurallar hepsi için geçerli.

## Her işte
1. Başlamadan önce son sürümü çek (`git pull`). Başka bir hesap az önce değişiklik yapmış olabilir.
2. Uygulama değiştiyse `index.html` içindeki `SURUM` numarasını artır.
3. `node tests/regression.test.js` çalıştır; geçmeden gönderme.
4. `main` dalına commit ve push et. Force push yapma.
5. Sahibine Türkçe, kısa ve sade cevap ver. Neyi denediğini, neyi deneyemediğini söyle.

## Bozulmaması gerekenler
- **Kayıtlı veriler.** `dk_` ile başlayan `localStorage` anahtarlarının adı ve biçimi değişmez; `localStorage.clear()` yok. Eski yedek dosyaları yüklenebilmeli.
- **`android/` ve `.github/`** klasörlerine sahibinden açık izin almadan dokunma. `android/` değişirse yeni APK kurulması gerekir: `android/app/build.gradle` içinde `versionCode` artar.
- **İmza:** APK'lar yeni "nox" anahtarıyla imzalanır (GitHub Secrets: `NOX_KEY_PASS`, `NOX_KEYSTORE_B64`; geçiş zinciri: `.github/signing/nox.lineage`). `apk.yml` içindeki imza adımı, sırlar, zincir ve `android/app/pp.jks` değiştirilmez ve silinmez; yoksa kurulu uygulamalar güncellenemez. Sırları yazdıran ya da dışarı aktaran iş akışı ekleme. `pp.jks` ile tek başına imzalanan APK geçiş yapmış telefonlara kurulamaz.
- **Eski APK ile yeni sayfa birlikte çalışır.** Telefon köprüsündeki (`window.PolePos`) yeni bir işlevi kullanmadan önce var olduğunu kontrol et.

## Tasarım
- Sade, premium ve kasmayan bir uygulama isteniyor.
- Görünüşü değiştirmeden önce örnek göster ve onay al.

## Yapı
- Uygulamanın neredeyse tamamı `index.html`; GitHub Pages'te yayınlanır, APK bu adresi açar.
- `sw.js`: önce internet, olmazsa kayıtlı sürüm.
- Çalışma günü **04:00'te** biter. Tarih hesabında `gun()`, `kaydir()`, `bugunOgle()` kullan; `Widget.java` aynı kuralı uygular.
- APK'yı GitHub Actions derler (`android/` değişince).
