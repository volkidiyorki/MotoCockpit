# MotoCockpit v0.1 — Android Studio project

Bu paket ilk arayüz ve USB güç olayı prototipidir.

## APK üretmenin en kolay yolu: GitHub Actions
1. GitHub'da boş bir repository oluştur.
2. Bu ZIP'i aç ve içindeki dosyaları repository'ye yükle.
3. `main` branch'ine gönder.
4. GitHub repository sayfasında **Actions** sekmesine gir.
5. **Build MotoCockpit APK** iş akışını açıp **Run workflow** seç.
6. İşlem tamamlanınca sayfanın altındaki **Artifacts** bölümünden
   `MotoCockpit-debug-apk` dosyasını indir.
7. ZIP içindeki `app-debug.apk` dosyasını Moto G15 Power'a aktar ve kur.

## Yerel derleme
Android Studio'da bu klasörü aç, Gradle senkronizasyonunu tamamla ve
Build > Build Bundle(s) / APK(s) > Build APK(s) seç.

## Bu sürümün kapsamı
- Kotlin + Jetpack Compose kokpit arayüzü
- Saat ve pil seviyesi
- USB harici güç bağlandı/kesildi yayınlarını alma
- Güç durumunu uygulama tercihleri içinde saklama

## Henüz tamamlanmayanlar
- 120 saniye sonra gerçek standby/ekran kilidi
- Ekranı arka plandan otomatik uyandırma
- GPS izin akışı ve canlı hız
- Çevrimiçi/çevrimdışı harita
- Bluetooth ve Wi-Fi telefon eşleştirme/entegrasyonu

Bu işlevler Android sürümü, Motorola güç yönetimi ve cihaz izinlerine göre
gerçek Moto G15 üzerinde test edilmelidir. Bu prototip henüz sürüşte
kullanılacak tamamlanmış bir navigasyon veya güvenlik sistemi değildir.
