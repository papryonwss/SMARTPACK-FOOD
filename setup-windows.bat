@echo off
setlocal
echo ============================================
echo  SMARTPACK FOOD - Setup Windows Keystore
echo ============================================
echo.

if exist "debug.keystore" (
    echo [OK] debug.keystore sudah ada di folder proyek.
    goto done
)

if exist "%USERPROFILE%\.android\debug.keystore" (
    echo Menyalin debug.keystore dari Android Studio...
    copy "%USERPROFILE%\.android\debug.keystore" "debug.keystore" >NUL
    if exist "debug.keystore" (
        echo [OK] debug.keystore berhasil disalin ke folder proyek.
        goto done
    )
)

echo Membuat debug.keystore lokal baru untuk build Debug...
where keytool >NUL 2>&1
if %ERRORLEVEL% neq 0 (
    echo [INFO] keytool tidak ditemukan di PATH.
    echo Buka proyek di Android Studio dulu, atau jalankan dari Terminal Android Studio.
    pause
    exit /b 1
)

keytool -genkeypair -v -storetype PKCS12 -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
if %ERRORLEVEL% equ 0 (
    echo [OK] debug.keystore berhasil dibuat.
) else (
    echo [ERROR] Gagal membuat debug.keystore.
    pause
    exit /b 1
)

:done
echo.
echo Selesai! Sekarang Anda bisa langsung Sync Gradle dan Build APK di Android Studio.
pause
endlocal
