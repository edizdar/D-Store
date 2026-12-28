# Changelog

All notable changes to **D Store** are documented in this file.

## [v1.0.8] — 2026-12-28

### Türkçe (TR)

#### Yeni Özellikler
- **Kota dostu canlı uygulama keşfi:** `catalog.json` CDN yüklemesine koşullu ETag (`If-None-Match`) destekli `/users/edizdar/events/public?per_page=100` delta taraması eklendi (`304 Not Modified` yanıtında **0 kota**, yeni yayında yalnızca **1 istek**).
- **Yeni uygulama metadata tamamlama:** `ReleaseEvent` ile yeni tespit edilen ve henüz `catalog.json`'da olmayan repolar için (yenileme başına en fazla 3 repo) açıklama ve varsayılan dal bilgisi çekilir.
- **Uygulamaya dönüşte otomatik yenileme:** `onAppResumed()` son başarılı yenilemenin üzerinden 2 dakika geçtiyse listeyi arka planda günceller.
- **Yeni katalog açıklamaları ve dil anahtarları:** `d-soy-agaci` ve `agpaylas` için TR/EN açıklamalar; `rateLimitCatalogFallback` ve `searchDone` metin anahtarları eklendi.

#### Hata Düzeltmeleri
- **Kart üzerindeki "İndir ve Kur" butonu düzeltildi:** Dış kart `Surface`'indeki `onClick = onDetailClick` kaldırıldı; artık **İndir ve Kur** / **APK Seç** doğrudan uygulama içi indirmeyi başlatır, detay penceresini açmaz.
- **Detay penceresinde GitHub yönlendirmesi düzeltildi:** Sağ alttaki ana onay butonu `GitHub'da Aç` yerine uygulama içi **İndir ve Kur** / **APK Seç** olarak değiştirildi; **APK Dosyaları** listesi **Sürüm Notları** üstüne taşındı ve **GitHub'da Aç** kaydırılan içeriğin altına ikincil buton olarak alındı.
- **Arama kutucuğunun açılışta klavye açması düzeltildi:** `MainActivity`'ye `windowSoftInputMode="stateAlwaysHidden|adjustResize"` eklendi ve arama çubuğu iki modlu `SearchBarControl` (gezinme/düzenleme) haline getirildi; klavye yalnızca dokununca veya **OK** tuşuna basınca açılır, **Geri** / **Aşağı ok** / **Ara** / **✓ Ara** ile kapanır.
- **Eski/yanlış `primaryApk` seçimi düzeltildi:** Hem Android istemcisinde hem `.github/workflows/update-catalog.yml` içinde sürüm öncelikli APK sıralaması eklendi (`KeepNotes-v2.2.apk`, `sismoradar_V2.0.apk`, `MediaViewer_v1.6.3.apk` gibi en yüksek sürüm ve debug olmayan APK seçilir).
- **Masaüstü-only son yayınlar yüzünden gizlenen APK'lar düzeltildi:** Katalog workflow'u, fallback tarama ve self-update kontrolü `/releases/latest` yerine son yayınları tarayarak `.apk` içeren en yeni yayını bulur (`AgPaylas v1.0.2`, `MediaViewer android-v1.6.3`).
- **Self-update indirme durumu ve simge yenileme:** `D-Store` kartı self-update indirilirken indiriliyor durumunu gösterir; manuel yenilemede `AppIconLoader.clearMissingCache()` sıfırlanır.

#### İyileştirmeler
- GitHub API `403`/`429` sınırına takılındığında manuel yenilemede kullanıcıya bilgilendirici `rateLimitCatalogFallback` mesajı gösterilir.
- `selectPrimaryApk`, `parseReleaseEventsJson`, `mergeCatalogWithEvents` ve yeni dil anahtarları için birim testler eklendi.

---

### English (EN)

#### New Features
- **Quota-friendly live app discovery:** Added conditional ETag (`If-None-Match`) delta syncing against `/users/edizdar/events/public?per_page=100` on top of CDN `catalog.json` (**0 quota** on `304 Not Modified`, **1 request** on new releases).
- **Metadata enrichment for new repos:** Fetches `description` and `default_branch` for brand-new repos discovered via `ReleaseEvent` that are not yet in `catalog.json` (capped at 3 lookups per refresh).
- **Auto-refresh on resume:** `onAppResumed()` refreshes the catalog automatically when at least 2 minutes have passed since the last successful refresh.
- **New descriptions & string keys:** Added curated TR/EN descriptions for `d-soy-agaci` and `agpaylas`, plus `rateLimitCatalogFallback` and `searchDone` strings.

#### Bug Fixes
- **Fixed card Download button opening Details:** Removed `onClick = onDetailClick` from the outer card `Surface` so **Download & Install** / **Choose APK** immediately starts in-app download instead of opening the detail dialog.
- **Fixed Detail dialog GitHub redirect:** Changed the dialog's primary confirm button from `Open on GitHub` to in-app **Download & Install** / **Choose APK**, moved **APK Files** above **Release Notes**, and moved **Open on GitHub** to a secondary button inside the scrolled body.
- **Fixed search bar auto-opening keyboard on launch:** Added `windowSoftInputMode="stateAlwaysHidden|adjustResize"` to `MainActivity` and introduced a two-state `SearchBarControl` (browse/edit) so the keyboard opens only when tapped or confirmed with **OK**, and closes on **Back** / **Down** / **Search** / **✓ Search**.
- **Fixed outdated `primaryApk` selection:** Added version-aware APK sorting in both the Android client and `.github/workflows/update-catalog.yml` (prefers non-debug and highest numeric version such as `KeepNotes-v2.2.apk`, `sismoradar_V2.0.apk`, `MediaViewer_v1.6.3.apk`).
- **Fixed hidden APK releases behind desktop-only latest releases:** Catalog workflow, fallback scan, and self-update check now inspect recent releases instead of only `/releases/latest` (`AgPaylas v1.0.2`, `MediaViewer android-v1.6.3`).
- **Self-update indicator & icon retry:** Shows downloading state on the `D-Store` card during self-update and clears `AppIconLoader.missingCache` on manual refresh.

#### Improvements
- Shows a non-blocking `rateLimitCatalogFallback` notice on manual refresh when GitHub returns `403`/`429`.
- Added unit tests for `selectPrimaryApk`, `parseReleaseEventsJson`, `mergeCatalogWithEvents`, and new string keys.

---

## [v1.0.7] — 2026-12-27
- Added cache-busting query parameter to `catalog.json` fetches and preferred live GitHub API on manual refresh.

## [v1.0.6] — 2026-12-27
- Switched catalog loading to static CDN `catalog.json` updated automatically by GitHub Actions.

## [v1.0.5] — 2026-12-27
- Added `[TR | EN]` segmented language toggle and bilingual description/release-note localization.

## [v1.0.4] — 2026-12-27
- Added real GitHub PNG/SVG app icon loading and HTTP `403` rate-limit handling.

## [v1.0.2] — 2026-12-27
- Initial public release of D Store.
