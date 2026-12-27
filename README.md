<p align="center">
  <img src="docs/logo.svg" alt="D Store Logo" width="104" height="104" />
</p>

<h1 align="center">D Store — v1.0.7</h1>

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
- **Otomatik GitHub APK Mağazası:** `github.com/edizdar` üzerindeki açık kaynak repoların en son release `.apk` varlıklarını paralel olarak tarar (fork ve arşiv repolar hariç).
- **Gerçek Uygulama Logoları / Simgeleri:** Her uygulamanın GitHub reposundaki PNG/SVG simge ve logosunu (`raw.githubusercontent.com`) otomatik indirir, önbellekte saklar ve SVG/PNG olarak net biçimde gösterir.
- **Modern Obsidian-Cam Arayüzü:** Aurora arka plan, her uygulama için özgün gradyan rozetler, sürüm/boyut/tarih etiketleri ve Android TV kumanda (D-pad) odak animasyonu.
- **Anlık Arama ve Çevrimdışı Önbellek:** Uygulama adı, açıklama veya repo adına göre anında filtreleme yapar; internet olmadığında son başarılı listeyi önbellekten gösterir.
- **Akıllı İndirme ve Kurulum:** Yüzdeli ilerleme çubuğu (`%` / MB), iptal desteği, çoklu APK seçici (`APK Seç (N)`), Android 8+ bilinmeyen kaynaklar izin yönlendirmesi ve `FileProvider` ile güvenli kurulum.
- **Sürüm Notları ve Detaylar:** Her uygulama için tam açıklama, kaydırılabilir sürüm notları, yayın tarihi, APK dosya listesi ve GitHub bağlantısı.
- **Responsive Tasarım:** Telefonda 1 sütun, tablette 2 sütun, Android TV / Box üzerinde 3 sütun ızgara yerleşimi.
- **Çift Dil (TR / EN):** Arayüz içinden tek dokunuşla dil değiştirme ve tercihi cihazda saklama.
- **Otomatik Güncelleme Kontrolü:** Açılışta sessiz ve **Hakkında** ekranından manuel GitHub sürüm kontrolü (`edizdar/D-Store`).

### Adım Adım Kullanım
1. [Releases](https://github.com/edizdar/D-Store/releases/latest) sayfasından `DStore-v1.0.7.apk` dosyasını indirip Android cihazınıza kurun.
2. Uygulamayı açtığınızda `github.com/edizdar` üzerindeki APK yayınlı tüm uygulamalar otomatik listelenir.
3. Üstteki arama çubuğuyla filtreleme yapabilir, **TR / EN** düğmesiyle dili değiştirebilirsiniz.
4. Bir uygulamanın **İndir ve Kur** düğmesine dokunun (birden fazla APK varsa **APK Seç** penceresi açılır).
5. İlk kurulumda Android 8+ **"Bilinmeyen uygulamaları yükle"** iznini verip geri döndüğünüzde kurulum otomatik başlar.
6. Ayrıntılar, sürüm notları ve GitHub bağlantısı için **Detay** düğmesini kullanın.
7. **Hakkında** penceresinden güncelleme kontrolü yapabilir veya indirilen APK önbelleğini temizleyebilirsiniz.

Detaylı kullanım rehberi için [GitHub Wiki (TR)](https://github.com/edizdar/D-Store/wiki/Kullanim-Rehberi-TR) sayfasına göz atın.

### Derleme
```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```
Çıktı APK: `app\build\outputs\apk\debug\DStore-v1.0.7.apk`

### Geliştirici ve Lisans
- Geliştirici: **Erol Dizdar** — [https://www.eroldizdar.tr](https://www.eroldizdar.tr)
- Lisans: [MIT](LICENSE)

---

## English (EN)

### Key Features
- **Automatic GitHub APK Store:** Scans public repositories under `github.com/edizdar` in parallel to list latest release `.apk` assets (excluding forks and archived repositories).
- **Real App Icons & Logos:** Automatically fetches each app's PNG/SVG logo from its GitHub repository (`raw.githubusercontent.com`), caches it on disk, and renders it crisply.
- **Modern Obsidian-Glass UI:** Ambient aurora backdrop, unique gradient monogram badges, version/size/date chips, and smooth Android TV D-pad focus animation.
- **Instant Search & Offline Cache:** Filters by app name, description, or repository name; displays the last cached catalog when offline.
- **Smart Download & Install:** Progress bar (`%` / MB), cancellation, multi-APK picker (`Choose APK (N)`), Android 8+ unknown sources permission redirect, and safe installation via `FileProvider`.
- **Release Notes & Details:** Full description, scrollable release notes, release date, APK asset list, and direct GitHub link.
- **Responsive Layout:** 1 column on phones, 2 columns on tablets, 3 columns on Android TV / Box.
- **Bilingual (TR / EN):** One-tap in-app language toggle saved across launches.
- **Self-Update Check:** Silent startup check and manual check from the **About** dialog (`edizdar/D-Store`).

### Step-by-Step Usage
1. Download `DStore-v1.0.7.apk` from [Releases](https://github.com/edizdar/D-Store/releases/latest) and install it on your Android device.
2. Launch D Store — all public APK releases from `github.com/edizdar` are scanned and listed automatically.
3. Filter with the search bar or switch language using the **TR / EN** button.
4. Click **Download & Install** (or **Choose APK** when multiple APKs exist for a release).
5. On Android 8+, grant **"Install unknown apps"** when prompted; installation resumes automatically when you return.
6. Use **Details** to read full release notes, inspect all APK assets, or open the release on GitHub.
7. Open **About** to check for D Store updates or clear the downloaded APK cache.

See the full guide on the [GitHub Wiki (EN)](https://github.com/edizdar/D-Store/wiki/User-Guide-EN).

### Build
```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```
Output APK: `app\build\outputs\apk\debug\DStore-v1.0.7.apk`

### Developer & License
- Developer: **Erol Dizdar** — [https://www.eroldizdar.tr](https://www.eroldizdar.tr)
- License: [MIT](LICENSE)
