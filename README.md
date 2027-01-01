# SMARTPACK FOOD (Versi 1.0 Lite)

**Smart Packaging, Smarter Food Monitoring**  
Aplikasi Android Berbasis **Kotlin + Jetpack Compose + Material Design 3** Untuk pemantauan Kesegaran Produk Pangan, Analisis Indikator Warna Kemasan (RGB, HEX, HSV, CIELAB, ΔE*ab), Prediksi Umur Simpan, Laporan PDF A4, dan Integrasi **ChatGPT tanpa API Key**. **Pengembang Aplikasi : 1. Dr. Nurhayati, S.TP., MP. 2. Syirril Ihromi, SP., MP. 3. Pangeran Apriyono Subirto, S.TP.** Copyright © 2027

---

## Cara Membuka di Android Studio (Rabbit 3 / Windows)

1. **Download & Ekstrak ZIP dari GitHub**
   - Unduh repository sebagai **ZIP** (`Code -> Download ZIP`).
   - Ekstrak ke folder path **pendek tanpa spasi** agar tidak terkena batas panjang path Windows (MAX_PATH), contoh:
     ```
     C:\AndroidProjects\SMARTPACK-FOOD
     ```

2. **Siapkan `debug.keystore` Lokal (Sekali Saja)**
   - File `debug.keystore` tidak ikut disimpan di GitHub (sesuai `.gitignore`).
   - Klik dua kali **`setup-windows.bat`** di folder root proyek untuk otomatis menyalin `%USERPROFILE%\.android\debug.keystore` (atau membuatnya dengan `keytool`), **atau** jalankan manual di Command Prompt:
     ```bat
     copy "%USERPROFILE%\.android\debug.keystore" debug.keystore
     ```

3. **Buka di Android Studio**
   - Buka **Android Studio** → **File → Open...**
   - Pilih folder root proyek yang berisi **`settings.gradle.kts`** (jangan memilih subfolder `app`).
   - Android Studio akan otomatis membuat `local.properties` sesuai lokasi Android SDK Windows Anda.

4. **Konfigurasi Gradle & SDK**
   - Gunakan **Gradle JDK 17 atau 21** (bawaan Android Studio: *Settings → Build, Execution, Deployment → Build Tools → Gradle*).
   - Proyek menggunakan **Gradle 9.3.1** (`gradle/wrapper/gradle-wrapper.properties`) dan **AGP 9.1.1**.
   - Jika diminta saat sync, instal **Android SDK Platform 37** melalui **Tools → SDK Manager**.
   - Klik **Sync Project with Gradle Files**.

5. **Build / Download File APK**
   - Melalui menu Android Studio: **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
   - Atau melalui Terminal Windows:
     ```bat
     gradlew.bat :app:assembleDebug
     ```
   - File APK hasil build tersedia di:
     ```
     app\build\outputs\apk\debug\app-debug.apk
     ```

---

## Catatan Penting

- **Tanpa API Key & Tanpa Firebase**: Aplikasi berjalan offline-first menggunakan **Room Database** lokal. Anda tidak perlu menambahkan `google-services.json` maupun API Key pada `.env`.
- **Foto Contoh Produk**: Foto contoh **Keripik Pisang** sudah dibundel di `app/src/main/res/drawable/sample_keripik_pisang.png` dan otomatis disalin ke folder Galeri `Pictures/SMARTPACK FOOD/` pada Android 10+.
- **Build Release**: Untuk menghasilkan APK *release*, siapkan keystore upload Anda sendiri dan atur variabel lingkungan `KEYSTORE_PATH`, `STORE_PASSWORD`, dan `KEY_PASSWORD`.
- **Disclaimer**: Hasil analisis SMARTPACK FOOD merupakan estimasi pendukung evaluasi mutu pangan dan tidak menggantikan pengujian laboratorium, mikrobiologi, serta penilaian keamanan pangan.
