# MG4 Başlangıç (`mg4_baslangic`)

MG4 EH32 ekranı için **uygulama çekmecesi + kenar kaydırma + direksiyon tuşu atama** uygulaması.

> **Bu uygulama launcher değildir.** HOME görevini üstlenmez, varsayılan başlatıcıyı değiştirmez.
> Agama / stok launcher neyse o kalır. Uygulama yalnızca:
> - sağ alt köşeden yukarı kaydırınca açılan **uygulama çekmecesini**,
> - soldan yukarı kaydırınca **geri tuşunu**,
> - direksiyon tuşlarını dinleyip **kısa/uzun basmaya eylem atamayı** sağlar.

Erişilebilirlik (accessibility) servisi kullanılmaz. Araçta sistem UID'si + platform imzası ile çalışır.

---

## ARAÇA KURULUM (USB BELLEK / DOSYA YÖNETİCİSİ)

> **APK'YI ÖNCE BİLGİSAYARDA USB BELLEĞE KOPYALA.**
> AŞAĞIDAKİ YOL, ARACIN KENDİ DOSYA YÖNETİCİSİNİ AÇIP APK'YI KURMAK İÇİNDİR.
> ARAMA KISMINA **DOSYA YÖNETİCİSİ** YAZINCA ÇIKAN UYGULAMA, ARACIN GİZLİ DOSYA YÖNETİCİSİDİR.

### COMFORT KULLANICILARI

1. **AYARLAR**'A TIKLA.
2. **GİZLİLİK POLİTİKASI**'NA GİR.
3. MAVİ RENKLİ LİNKİ GÖRÜNCE, POLİTİKA SAYFASINDA LİNKE **BASILI TUT**.
4. **AÇ** SEÇENEĞİNE BAS.
5. ÜSTTEKİ **URL** KISMINA TIKLA; KLAVYE AÇILSIN.
6. **"/"** TUŞUNA **BASILI TUT**; DİŞLİ (AYARLAR) SİMGESİ ÇIKINCA **BASILI TUTMAYI BIRAK**.
7. **DİLLER** SEÇENEĞİNE BAS.
8. EN SAĞ ÜSTTEKİ **ARAMA** TUŞUNA BAS.
9. **DOSYA YÖNETİCİSİ** YAZ.
10. DOSYA YÖNETİCİSİ AÇILINCA EN ALTTAKİ **DOSYALAR** SEÇENEĞİNE BAS.
11. FLASH BELLEĞİ BUL.
12. APK'YI KUR.

### LUXURY KULLANICILARI

1. ARACA **İNTERNET** VER (WIFI VEYA MOBİL VERİ).
2. **MÜZİK**'E BAS.
3. **AMAZON MUSIC** SEÇ.
4. KULLANICI / METİN KISMINA GİR; KLAVYE AÇILSIN.
5. **"@"** TUŞUNA **BASILI TUT**; DİŞLİ (AYARLAR) SİMGESİ ÇIKINCA **BASILI TUTMAYI BIRAK**.
6. **DİLLER** SEÇENEĞİNE BAS.
7. EN SAĞ ÜSTTEKİ **ARAMA** TUŞUNA BAS.
8. **DOSYA YÖNETİCİSİ** YAZ.
9. DOSYA YÖNETİCİSİ AÇILINCA EN ALTTAKİ **DOSYALAR** SEÇENEĞİNE BAS.
10. FLASH BELLEĞİ BUL.
11. APK'YI KUR.

### KURULUMDAN SONRA

1. UYGULAMAYI AÇ.
2. **AYARLAR → SİSTEM → EKRAN ÜSTÜ İZNİ** "VAR" OLMALI. "YOK" İSE **İZİN VER**'E BAS.
3. SAĞ ALT KÖŞEDEN YUKARI KAYDIRARAK ÇEKMECEYİ TEST ET.
4. AYARLAR → **YENİ TUŞ ÖĞREN** İLE DİREKSİYON TUŞUNU ATA.

> KURULUM İÇİN HAZIR DOSYA: `dist\MG4_Baslangic_v1.1_release.apk`
> BU APK PLATFORM İMZALIDIR; NORMAL "BİLİNMEYEN KAYNAK" İZNİYLE KURULABİLİR.

---

## Özellikler

| Özellik | Davranış |
|---|---|
| **Sol alt köşeden yukarı kaydırma** | Geri tuşu (sistem geri tuşu enjekte edilir) |
| **Sağ alt köşeden yukarı kaydırma** | Uygulama çekmecesi veya seçilen herhangi bir uygulama |
| **Uygulama çekmecesi** | Cihazdaki tüm başlatılabilir uygulamalar, 1920×720 için 8 sütuna kadar ızgara |
| **Direksiyon tuşları** | SAIC `com.saic.keyevent.hardkey.report` broadcast'i dinlenir |
| **Kısa / uzun basma** | Her tuşa ayrı eylem atanır |
| **Tuş öğren** | "Yeni tuş öğren" → tuşa bas → kod yakalanır → atama ekranı açılır |
| **İlk kurulum sihirbazı** | Ne yaptığını anlatır; "kısayol kur" derse hedef + tuş seçimi/kaydı yaptırır |
| **Do not remap** | Tuş tüketilmez; arama, ses, medya gibi orijinal işlevler aynen çalışır |
| **Kapat** | Çekmece sağ üstteki **Kapat** ile veya geri tuşuyla kapanır |

Varsayılan:

- **286** (KeyMapper Pro'nun `unknown key 286` dediği telefon / sağ yıldız tuşu) → **uzun basma: uygulama çekmecesi**.
- Kısa basma boş; telefonun kendi kısa basma davranışı bozulmaz.

---

## İLK KURULUM SİHİRBAZI

Uygulama ilk kez açıldığında otomatik olarak bir kurulum sihirbazı gelir:

1. **Hoş geldiniz** — uygulamanın launcher olmadığını, çekmece / geri / tuş atamayı anlatır.
2. **Kısayol kurmak ister misiniz?** — Evet / Hayır.
3. Evet ise **Kısayol neyi açsın?**
   - Uygulama çekmecesi
   - Başka bir uygulama → kurulu uygulama listesinden seçim
4. **Nasıl açılsın?**
   - **Tuş seç** → listeden tuş + kısa/uzun basma
   - **Tuş kaydet** → direksiyondaki tuşa bas, otomatik algılansın
5. **Kurulum tamam** — özet gösterilir; çekmeceye veya Ayarlar'a geçilir.

"Şimdilik geç" derseniz sihirbaz bir daha açılmaz; her şeyi sonradan
**Ayarlar → Yeni tuş öğren** ile yapabilirsiniz.

---

## Tuş dinleme gerçekten `com.saic.keyevent.hardkey.report` mu?

Evet. Bu tahmin değil; aynı araçta çalışan iki bağımsız projede ve logcat kayıtlarında doğrulanmış:

- `MG4_V3` (DriveHub Dort): `MG4ControlService` bu action'ı `RECEIVER_EXPORTED` ile kaydediyor.
  `LESSONS_LEARNED.md` §7'de "Logcat'ten Doğrulanan" başlığıyla extra adları yazılı.
- `DiAuto-MG4`: `CarKeyBroadcastReceiver` aynı action'ı kullanıyor.
  `PhysicalButtonEventDecoder` R69 EOL `PhysicalKeysBroadcastReceiver` kodlarını çözüyor
  (5/16 telefon, 17 sol yıldız, 286/18 sağ yıldız, 287 asistan, 301 play/pause).

Broadcast extra'ları:

```java
int keyCode  = intent.getIntExtra("android.intent.extra.hardkey.keycode", -1);
boolean down = intent.getBooleanExtra("android.intent.extra.hardkey.down", false);
boolean longPress = intent.getBooleanExtra("android.intent.extra.hardkey.longpress", false);
```

Bu yüzden uygulama sistem UID'siyle çalışsa bile **erişilebilirlik servisine ihtiyaç duymaz**.
Broadcast yalnızca dinlenir; `abortBroadcast()` çağrılmaz. Orijinal tuş işlevi korunur.

> Not: Bazı firmware'lerde telefon tuşu `5`/`16`, bazılarında `286`/`291` olarak gelebilir.
> Uygulama hepsini listeler ve bilinmeyen kodları da otomatik öğrenir.

---

## Tuş kodları

| Kod | Tuş |
|---|---|
| 5 / 16 | Telefon (bazı firmware) |
| 17 | Sol yıldız ★ |
| 18 / 286 | Sağ yıldız ★ / Telefon (286 = KeyMapper'ın `unknown key 286`'sı) |
| 291 | Telefon |
| 287 | Sesli asistan |
| 301 | Direksiyon medya oynat/duraklat |
| 6 / 7 / 8 / 9 / 10 | Direksiyon yön / OK |
| 23 | Merkez / OK |
| 24 / 25 | Ses + / Ses − |
| 87 / 88 | Sonraki / önceki parça |
| 110 | Kaynak |
| 164 | Sessiz |
| 3 / 4 | Home / Geri |
| 187 | Son kullanılanlar |

Atanabilir eylemler:

- Atanmadı
- Uygulama çekmecesi
- Uygulama aç
- Geri
- Ana ekran (mevcut launcher'ı açar)
- Son kullanılanlar
- Bildirimler
- MG4 Başlangıç ayarları

---

## Kurulum (araç)

Gereksinimler:

- MG4 EH32 (Android Automotive)
- Android Studio / Android SDK + platform-tools
- USB hata ayıklama

### En kolay yol

Proje kökündeki **`install.bat`**:

1. `assembleCarDebug` ile platform imzalı APK üretir
2. `adb install -r` ile yükler
3. Ekran üstü + bildirim iznini verir
4. Uygulamayı açar

**Varsayılan launcher'a dokunmaz.** Agama/stok launcher neyse o kalır.

### Elle

```bat
gradlew assembleCarDebug
adb install -r app\build\outputs\apk\car\debug\app-car-debug.apk
adb shell appops set com.mg4.baslangic SYSTEM_ALERT_WINDOW allow
adb shell am start -n com.mg4.baslangic/.MainActivity
```

> APK, `tools/platform.p12` (AOSP platform test key, parola `android`, alias `platform`) ile imzalanır.
> `sharedUserId="android.uid.system"` nedeniyle normal debug imzalı APK kurulamaz.
> Daha önce farklı imzayla kurulmuş sürüm varsa `adb uninstall com.mg4.baslangic` gerekir.

---

## Android Studio

Projeyi bu klasörden aç: `C:\Users\merth\StudioProjects\mg4_baslangic`.

Build variant seçimi:

- **`carDebug`** → araç için. `sharedUserId=android.uid.system`, platform imzası.
- **`simDebug`** → AVD/emülatör için. Ayrı paket (`com.mg4.baslangic.sim`), sistem UID'si yok.

Android Studio'da **Build Variants** panelinden `carDebug` veya `simDebug` seçilir.
Run tuşu seçili varyantı kurar.

---

## AVD'de test

MG4 AVD'si (`MG4`, 1920×720, Android 12) ile test edilebilir.

### Otomatik

```bat
test_avd.bat
```

Bu script:
1. `simDebug` APK'sını üretir,
2. Çalışan bir emülatör yoksa **`MG4` AVD'sini kendisi başlatır** (ilk açılış 1–2 dakika sürebilir),
3. Yalnızca `emulator-*` seri numarasına kurar (yanlışlıkla araca kurmaz),
4. Overlay iznini verir ve uygulamayı tam ekran açar.

AVD'yi elle başlatmak istersen Android Studio → **Device Manager** → `MG4` → **Start**.

### Elle

```bat
gradlew assembleSimDebug
adb install -r app\build\outputs\apk\sim\debug\app-sim-debug.apk
adb shell appops set com.mg4.baslangic.sim SYSTEM_ALERT_WINDOW allow
adb shell am start -n com.mg4.baslangic.sim/com.mg4.baslangic.MainActivity
```

### AVD'de neler test edilir?

- Uygulama çekmecesi ve 8 sütunlu ızgara
- Ayarlar ekranı
- Sağ alt kaydırma → çekmece
- Tuş dinleme ve "Yeni tuş öğren"
- Broadcast ile tuş atama
- Sol alt kaydırma → geri **çalışmaz** (sim paketinde sistem UID yok)

Tuş broadcast'ini elle göndermek:

```bat
adb shell am broadcast -a com.saic.keyevent.hardkey.report ^
  --ei android.intent.extra.hardkey.keycode 286 ^
  --ez android.intent.extra.hardkey.down true ^
  --ez android.intent.extra.hardkey.longpress true
```

---

## Ayarlar

- **Kaydırma hareketleri**
  - Aç/kapat, sol-sağ yer değiştir
  - Sağ kaydırma hedefi (çekmece / uygulama)
  - Kaydırma alanı yüksekliği (12–40 dp)
  - Geri tuşunu test et
- **Direksiyon / donanım tuşları**
  - Tuş dinleme aç/kapat
  - **Yeni tuş öğren** (KeyMapper gibi)
  - Uzun basma süresi
  - Son algılanan tuş (canlı)
  - Her tuş için kısa / uzun atama
  - Öğrenilen tuşları temizle
- **Sistem**
  - Sistem UID durumu
  - Ekran üstü izni
  - Servisi yeniden başlat
  - Ayarları sıfırla

"Yeni tuş öğren" açıkken atanmış eylemler geçici olarak durdurulur; tuşa basınca yalnızca kod yakalanır ve atama ekranı açılır.

---

## Proje yapısı

```
mg4_baslangic/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/mg4/baslangic/
│   │   ├── MainActivity.java            # uygulama çekmecesi (launcher değil)
│   │   ├── SettingsActivity.java        # ayarlar + tuş öğrenme
│   │   ├── AppPickerActivity.java       # uygulama seçici
│   │   ├── model/                       # AppInfo, AppRepository
│   │   ├── ui/                          # adaptörler
│   │   ├── settings/                    # Prefs, Actions, Keycodes, KeyStore
│   │   ├── service/
│   │   │   ├── EdgeSwipeService.java    # kenar şeritleri + hardkey dinleyici
│   │   │   ├── HardkeyRouter.java       # kısa/uzun basma yönlendirmesi
│   │   │   └── BootReceiver.java
│   │   └── system/                      # BackKeyInjector, OverlayPermission
│   └── res/
├── tools/platform.p12                   # platform imza anahtarı
├── install.bat                          # araç kurulumu (carDebug)
├── test_avd.bat                         # AVD testi (simDebug)
└── README.md
```

---

## Sorun giderme

### "App not installed" / paket ayrıştırılamadı

- Eski sürüm farklı anahtarla imzalanmıştır: `adb uninstall com.mg4.baslangic` sonra tekrar yükle.
- Platform imzası kontrolü:

```bat
apksigner verify --print-certs app\build\outputs\apk\car\debug\app-car-debug.apk
```

SHA-1 `27:19:6E:38:6B:87:5E:76:AD:F7:00:E7:EA:84:E4:C6:EE:E3:3D:FA` olmalı.

### Kenar kaydırma çalışmıyor

- Ayarlar → Sistem → **Ekran üstü izni** "Var" olmalı.
- `adb shell appops set com.mg4.baslangic SYSTEM_ALERT_WINDOW allow`
- Kaydırma yüksekliğini artır.

### Geri tuşu çalışmıyor

- Sistem UID kontrolü: `adb shell dumpsys package com.mg4.baslangic | findstr userId` → `1000` olmalı.
- Logcat: `adb logcat -s MG4_BACK MG4_SERVICE`

### Tuş görünmüyor

- Ayarlar → **Tuş dinleme** açık olmalı.
- Logcat: `adb logcat -s MG4_KEYS MG4_SERVICE`
- "Son algılanan tuş" alanı canlı güncellenir.
- USB klavye tuşları SAIC broadcast'ine girmez; yalnızca araç tuşları gelir.

### Çekmece açılınca önceki uygulama kapanıyor

Bu normaldir: çekmece ayrı bir Activity'dir, geri/Kapat ile önceki uygulamaya döner.

---

## Teknik notlar

- `android:sharedUserId="android.uid.system"` yalnızca **car** varyantında.
- Geri tuşu: `InputManager.injectInputEvent` (reflection, `INJECT_EVENTS`); olmazsa `input keyevent 4`.
- Kenar şeritleri `TYPE_APPLICATION_OVERLAY`; izin AppOps ile otomatik verilir.
- Çekmece ve ayarlar `ActivityOptions` fullscreen + `resizeableActivity="false"` ile açılır; AVD'nin desktop/freeform modunda küçük pencerede açılmaz.
- Servis `START_STICKY` + `android:persistent="true"`; açılışta `BootReceiver` başlatır.
- Uygulama adı `mg4_baslangic`, paket `com.mg4.baslangic`, sürüm `1.1`.
