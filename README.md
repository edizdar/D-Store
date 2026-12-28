<p align="center">
  <img src="docs/logo.svg" alt="D Store Logo" width="104" height="104" />
</p>

<h1 align="center">D Store — v1.0.8</h1>

<p align="center">
  <strong>Türkçe / English</strong><br/>
  Erol Dizdar'ın GitHub üzerindeki APK yayınlı tüm uygulamalarına telefon, tablet ve Android TV / Box cihazlardan doğrudan erişim sağlayan bağımsız Android mağaza uygulaması.
</p>

<p align="center">
  <a href="https://github.com/edizdar/D-Store/releases/latest"><strong>Son Sürümü İndir (APK) / Download Latest APK</strong></a> •
  <a href="https://github.com/edizdar/D-Store/wiki"><strong>Wiki &amp; Kullanım Rehberi / User Guide</strong></a>
</p>

<p align="center">
  <img src="docs/screenshot-tv.png" alt="D Store Android TV Screenshot" width="820" />
</p>

---

## Türkçe (TR)

### Öne Çıkan Özellikler
- **Kota Dostu Canlı Uygulama Keşfi:** `raw.githubusercontent.com/edizdar/D-Store/main/catalog.json` (0 API kotası) üzerine koşullu ETag (`If-None-Match`) ile `/users/edizdar/events/public` delta taraması yapar (`304 Not Modified` = 0 kota, yeni yayın = 1 istek). Uygulamaya geri dönüldüğünde (2 dk sonrası) otomatik yeniler.
- **Sürüm Öncelikli APK ve Çoklu Yayın Taraması:** Bir reponun en son yayını masaüstü odaklı olsa bile en yeni `.apk` içeren yayını bulur; aynı yayında birden fazla APK varsa debug olmayan en yüksek sürümü varsayılan olarak seçer.
- **Gerçek Uygulama Logoları / Simgeleri:** Her uygulamanın GitHub reposundaki PNG/SVG simge ve logosunu (`raw.githubusercontent.com`) otomatik indirir, önbellekte saklar ve SVG/PNG olarak net biçimde gösterir.
- **Modern Obsidian-Cam Arayüzü:** Aurora arka plan, her uygulama için özgün gradyan rozetler, sürüm/boyut/tarih etiketleri ve Android TV kumanda (D-pad) odak animasyonu.
- **TV/D-Pad Dostu İki Modlu Arama ve Çevrimdışı Önbellek:** Arama kutusu açılışta veya D-pad ile gezinirken klavyeyi otomatik açmaz; yalnızca dokununca veya **OK** tuşuna basınca etkinleşir. İnternet olmadığında son başarılı listeyi önbellekten gösterir.
- **Doğrudan Uygulama İçi İndirme ve Kurulum:** Kartlardaki **İndir ve Kur** düğmesi ve **Detay** penceresindeki ana onay düğmesi GitHub'a yönlendirmeden doğrudan uygulama içinde indirir ve `FileProvider` ile kurulumu başlatır. Yüzdeli ilerleme çubuğu (`%` / MB), iptal desteği, çoklu APK seçici (`APK Seç (N)`) ve Android 8+ bilinmeyen kaynaklar izin yönlendirmesi içerir.
- **Sürüm Notları ve Detaylar:** Her uygulama için tam açıklama, üstte konumlandırılmış tıklanabilir APK listesi, kaydırılabilir sürüm notları, yayın tarihi ve ikincil **GitHub'da Aç** bağlantısı.
- **Responsive Tasarım:** Telefonda 1 sütun, tablette 2 sütun, Android TV / Box üzerinde 3 sütun ızgara yerleşimi.
- **Çift Dil (TR / EN):** Arayüz içinden tek dokunuşla dil değiştirme ve tercihi cihazda saklama.
- **Otomatik Güncelleme Kontrolü:** Açılışta sessiz ve **Hakkında** ekranından manuel GitHub sürüm kontrolü (`edizdar/D-Store`).

### Adım Adım Kullanım
1. [Releases](https://github.com/edizdar/D-Store/releases/latest) sayfasından `DStore-v1.0.8.apk` dosyasını indirip Android cihazınıza kurun.
2. Uygulamayı açtığınızda `github.com/edizdar` üzerindeki APK yayınlı tüm uygulamalar otomatik listelenir (yeni yayınlar ETag delta kontrolüyle anında görünür).
3. Arama çubuğuna gidip **OK / dokunma** ile aramayı etkinleştirin; **Geri**, **Aşağı ok** veya **✓ Ara** ile gezinmeye dönün. **TR / EN** düğmesiyle dili değiştirebilirsiniz.
4. Bir uygulamanın **İndir ve Kur** düğmesine dokunun (birden fazla APK varsa **APK Seç** penceresi açılır).
5. İlk kurulumda Android 8+ **"Bilinmeyen uygulamaları yükle"** iznini verip geri döndüğünüzde kurulum otomatik başlar.
6. Ayrıntılar, APK listesi, sürüm notları ve ikincil **GitHub'da Aç** bağlantısı için **Detay** düğmesini kullanın.
7. **Hakkında** penceresinden güncelleme kontrolü yapabilir veya indirilen APK önbelleğini temizleyebilirsiniz.

Detaylı kullanım rehberi için [GitHub Wiki (TR)](https://github.com/edizdar/D-Store/wiki/Kullanim-Rehberi-TR) sayfasına göz atın.

### Derleme
```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```
Çıktı APK: `app\build\outputs\apk\debug\DStore-v1.0.8.apk`

### Geliştirici ve Lisans
- Geliştirici: **Erol Dizdar** — [https://www.eroldizdar.tr](https://www.eroldizdar.tr)
- Lisans: [MIT](LICENSE)

---

## English (EN)

### Key Features
- **Quota-Friendly Live App Discovery:** Loads `raw.githubusercontent.com/edizdar/D-Store/main/catalog.json` (0 API quota) and merges conditional ETag (`If-None-Match`) `/users/edizdar/events/public` release deltas (`304 Not Modified` = 0 quota, new release = 1 call). Auto-refreshes when resuming the app after 2 minutes.
- **Version-Aware APK & Multi-Release Scanning:** Finds the newest release containing an `.apk` even when a repository's latest release is desktop-only, and selects the highest-version non-debug APK as primary.
- **Real App Icons & Logos:** Automatically fetches each app's PNG/SVG logo from its GitHub repository (`raw.githubusercontent.com`), caches it on disk, and renders it crisply.
- **Modern Obsidian-Glass UI:** Ambient aurora backdrop, unique gradient monogram badges, version/size/date chips, and smooth Android TV D-pad focus animation.
- **TV/D-Pad-Friendly Two-State Search & Offline Cache:** The search bar never auto-opens the soft keyboard on launch or D-pad browsing; it activates only when tapped or confirmed with **OK**. Displays the last cached catalog when offline.
- **Direct In-App Download & Install:** Both card **Download & Install** buttons and the **Details** dialog primary button download directly inside the app (without redirecting to GitHub) and install via `FileProvider`. Includes progress bar (`%` / MB), cancellation, multi-APK picker (`Choose APK (N)`), and Android 8+ unknown sources permission redirect.
- **Release Notes & Details:** Full description, top-positioned clickable APK list, scrollable release notes, release date, and secondary **Open on GitHub** link.
- **Responsive Layout:** 1 column on phones, 2 columns on tablets, 3 columns on Android TV / Box.
- **Bilingual (TR / EN):** One-tap in-app language toggle saved across launches.
- **Self-Update Check:** Silent startup check and manual check from the **About** dialog (`edizdar/D-Store`).

### Step-by-Step Usage
1. Download `DStore-v1.0.8.apk` from [Releases](https://github.com/edizdar/D-Store/releases/latest) and install it on your Android device.
2. Launch D Store — all public APK releases from `github.com/edizdar` are listed automatically (brand-new releases appear via ETag delta sync).
3. Select the search bar and tap / press **OK** to open the keyboard; press **Back**, **Down**, or **✓ Search** to return to browsing. Switch languages with the **TR / EN** button.
4. Click **Download & Install** (or **Choose APK** when multiple APKs exist for a release).
5. On Android 8+, grant **"Install unknown apps"** when prompted; installation resumes automatically when you return.
6. Use **Details** to pick APK files directly, read release notes, or use the secondary **Open on GitHub** button.
7. Open **About** to check for D Store updates or clear the downloaded APK cache.

See the full guide on the [GitHub Wiki (EN)](https://github.com/edizdar/D-Store/wiki/User-Guide-EN).

### Build
```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```
Output APK: `app\build\outputs\apk\debug\DStore-v1.0.8.apk`

### Developer & License
- Developer: **Erol Dizdar** — [https://www.eroldizdar.tr](https://www.eroldizdar.tr)
- License: [MIT](LICENSE)
