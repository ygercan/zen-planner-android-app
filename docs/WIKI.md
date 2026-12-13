# Zen Planner — Proje Wikisi

## 1. Proje Vizyonu
Zen Planner, piyasadaki karmaşık SaaS/ERP panolarından uzak; sakin, sıcak taş (`#F4F2ED`) ve sıcak kömür (`#151412`) estetiğine sahip, dikkat dağıtmayan kişisel yaşam planlayıcısıdır.

Hedef: Tek bir ortak React/TypeScript çekirdeği üzerinden **Windows, macOS, Web/PWA ve Mobil** cihazların offline-first şekilde birbirine bağlanması.

---

## 2. Mimari ve Teknoloji Kararları

| Katman | Seçim | Açıklama |
| :--- | :--- | :--- |
| **Arayüz** | React 19 + TypeScript + Vite + Tailwind CSS v4 | Hafif, bileşen tabanlı, sıfır ağır UI framework yükü |
| **Zengin Not Editörü** | TipTap (`StarterKit`, `Underline`, `TextAlign`, `Highlight`, `TaskList`) | WebView2 (Windows) ve WebKit (macOS) uyumlu kağıt defter deneyimi |
| **Yerel Veri** | `localStorage` (`zen-planner-v1`) + JSON Yedek/Geri Yükle | İnternetsiz 0 ms açılış; sürüm geçişlerinde otomatik migrasyon |
| **Tarih Motoru** | `src/utils/date.ts` (Yerel saat dilimi) | Açılışta otomatik bugüne geçiş, gece yarısı dönümü takibi |
| **Masaüstü Çekirdeği** | **Tauri v2** (`src-tauri/`) | Sistem WebView (Edge WebView2 / Safari WebKit) + Rust çekirdeği |
| **Otomatik Güncelleme** | `tauri-plugin-updater` + `tauri-plugin-process` | Ed25519 imzalı `latest.json` üzerinden tek tıkla güncelleme |
| **CI/CD** | GitHub Actions (`windows-latest` + `macos-latest`) | `v*` etiketi push edildiğinde `Swatinem/rust-cache@v2` ile otomatik derleme ve yayın |

### Electron → Tauri v2 Gerçek Ölçüm Karşılaştırması
Proje başlangıçta Electron (`v0.1.0`–`v0.2.0`) ile doğrulandı, ardından canlı ölçüm sonrası tamamen **Tauri v2**’ye (`v0.3.0+`) geçirildi:

| Metrik | Electron (`v0.2.0`) | Tauri v2 (`v0.3.0`) | Fark |
| :--- | :--- | :--- | :--- |
| **Windows Kurulum (`.exe`)** | `118,77 MB` | `3,05 MB` | **~39x küçük** |
| **macOS Paket (`.dmg`)** | `119,34 MB` | `4,48 MB` | **~26x küçük** |
| **Görev Yöneticisi RAM (Uygulama)** | `177,8 MB` | `3,7 MB` | **~48x hafif** |

---

## 3. Modüller ve Yetenekler (9 Modül + Ayarlar)

Tüm modüllerde tam **Ekle / Düzenle / Sil (CRUD)** ve satır içi düzenleme desteği bulunur:

1. **Bugün:** Dinamik **Zen Denge Taşları** (`ZenStones.tsx`), gün bazlı ilerleme (`DayLog`), haftalık halka şeridi (`< / >` hafta geçişi, `Bugün`), İş/Özel/Bakım hızlı kartları, Saatlik Program, Takipçiler, Su Sayacı ve Günlük Enerji.
2. **İş:** `Gün | Hafta` görünümü, öncelik (`Yüksek/Orta/Düşük`) etiketleme, Devredenler (`Carryover` → tek tıkla bugüne taşıma).
3. **Takvim:** Gerçek aylık ızgara, `● Bu ay` / `Bu aya dön` ayrımı, güne tıklayıp hızlı etkinlik ekleme, öne çıkanlar düzenleme.
4. **Alışveriş:** Sade alışveriş listeleri (`Haftalık Market`, `Temel Ev İhtiyaçları`) + kategori (`Market/Ev`) etiketleme ve satır içi düzenleme.
5. **Bakım:** `Rutin | Ürünler` alt sekmeleri, Sabah/Akşam/Ekstra adımları, ürün notları.
6. **Spor:** Haftalık antrenman hedefi, `Kuvvet / Kardiyo / Mobilite` süre dağılım çubuğu, gerçek aya göre koyu Antrenman Günleri takvimi.
7. **Alışkanlıklar:** 7 günlük zincir matrisi, seri (`streak`) ve tamamlanma oranı.
8. **Notlar:** TipTap zengin kağıt editör (`H1–H3`, `P`, `Aa` Sans/Serif/Mono, `B/I/U/S`, Vurgu, Sol/Orta/Sağ hizalama, Madde/Numaralı/Kontrol listeleri, Alıntı, Ayırıcı, Undo/Redo).
9. **Finans:** Ay seçici (`< Ay Yıl >`), `Gider | Gelir` işlem ekleme, ayrı Gelir ve Harcama kayıtları, Bütçe/Gelir hedefi düzenleme, Aylık Faturalar, Kategori dağılımı ve **Rapor Al** ile özel **A4 Zen PDF Raporu** (`FinanceReportModal.tsx`).
10. **Ayarlar (`SettingsModal.tsx`):** Modülleri aç/kapa & sırala, 3’lü Tema (`Sistem / Açık / Koyu` — Windows temasına otomatik uyum), Su & Spor hedefleri, JSON yedek indir/geri yükle ve demo sıfırlama.

---

## 4. Sürüm Geçmişi

| Sürüm | Öne Çıkanlar |
| :--- | :--- |
| **`v0.1.0` – `v0.1.1`** | İlk 9 modüllü MVP + Electron `electron-updater` canlı güncelleme doğrulaması |
| **`v0.2.0`** | Finans bütçe düzenleme, özel Zen Taşları ikonu, 3 modlu tema (`Sistem/Açık/Koyu`), `420x620` min pencere + ilk Tauri v2 kıyaslaması |
| **`v0.3.0`** | **Tauri v2-only** geçişi, Electron temizliği, Ed25519 imzalı `tauri-plugin-updater` |
| **`v0.3.1`** | Günlük özet `%75` sabit kalma hatası düzeltildi (`DayLog` ile her güne özel hesaplama), `Swatinem/rust-cache@v2` eklendi |
| **`v0.4.0` – `v0.4.1`** | Ayarlar penceresi (modül aç/kapa & sıralama, hedefler, JSON geri yükle), haftalık yemek planı kaldırıldı, tüm modüllerde satır içi CRUD, portal modal düzeltmesi |
| **`v0.5.0`** | **Faz 1:** Gerçek zamanlı tarih motoru + bugüne otomatik geçiş, TipTap zengin Notlar editörü, Finans aylık gelir/gider + özel A4 PDF raporu |
| **`v0.5.1`** | Finans & Takvim’de `● Bu ay` rozeti vs `Bu aya dön` buton ayrımı, tasarım referansı `ref-02` eklendi |
| **`v0.6.0`** | **Faz 2:** `Bugün` ekranı **12 sütunlu Sürüklenebilir & Boyutlandırılabilir Modüler Bento Grid** motoru (`BentoSection.tsx`), normal modda sıfır görsel gürültü, **Düzeni Özelleştir** modu (sürükle-bırak + sıra okları, `1/3`–`Tam` genişlik, `K / N / G` yoğunluk, gizle/geri getir, yeni modüler **Finans Özeti** kartı ve `localStorage` kalıcılığı) |
| **`v0.6.1`** | Tauri v2 (`dragDropEnabled: false`) uyumlu Pointer Event tabanlı Bento sürükle-bırak düzeltmesi + bağımsız **Geliştirici Bileşen Havuzu** (`docs/ui-kit.html`) |
| **`v0.6.2`** | Özel iOS tarzı sınırlı 2D Widget Tuvali (`ZenWidgetGrid.tsx`): %35 çakışma eşiği, akıllı 1'e 1 takas, üzerinden geçilen kartların geri dönmesi, `MAX_ROWS=32` tuval sınırı, `Serbest Yerleşim` / `Üste Yasla` geçişi, kenar/köşeden canlı boyutlandırma + `openapps.pro` referansı |

---

## 5. Tasarım & Açık Kaynak Referansları
Görsel referanslar [docs/refs/README.md](./refs/README.md) altında tutulur (`ref-01` koyu nokta-ızgaralı buzlu cam yüzey, `ref-02` açık tonlu katmanlı yüzen kartlar).

* **Geliştirici Bileşen Havuzu (UI Kit):** Tüm kart, boyut/yoğunluk, buton, ok, seçim kutusu ve gösterge bileşenlerini canlı test etmek için [docs/ui-kit.html](./ui-kit.html) dosyasını tarayıcıda açabilirsiniz.
* **Açık Kaynak & Uygulama Dizini Referansı:** [Open Apps Pro (`https://openapps.pro/`)](https://openapps.pro/) — ilerideki fazlar ve açık kaynak alternatif / teknik araştırma referansı.

---

## 6. Yol Haritası (Local-First Milestone Modeli)
* **Milestone 0 – 1 (Tamamlandı):** Mevcut sistem koruması, demo vs gerçek kullanıcı verisi ayrımı (`clearAllData`), mobil PWA düzeni (`Takvim`, `Alışkanlıklar`, `İş` ileri tarihli görevler, sadeleştirilmiş `%` göstergeleri ve GitHub Pages yayını).
* **Milestone 2 (Aktif):** Gerçek çevrimdışı PWA (`vite-plugin-pwa` / Workbox Service Worker ile internet yokken açılış) + gerçek kullanım senaryolarının test edilmesi.
* **Milestone 3 – 4 (Sonraki):** Yerel veri güvenilirliği ve Ortak Veri Katmanı (`Dexie / IndexedDB` + Repository katmanı + kayıpsız `localStorage` migrasyonu + ISO zaman damgaları + kayıt hatası uyarısı).
* **Milestone 5:** Tek kullanıcı hesaplı, isteğe bağlı kapatılabilen cihazlar arası senkronizasyon (`updated_at`, `deleted_at`, `device_id`, çakışma çözümü).
* **Milestone 6:** macOS Tauri sürümü + gerekirse Tauri Mobile (iOS / Android) + görsel yüzey dokuları (`ref-01` / `ref-02`).
