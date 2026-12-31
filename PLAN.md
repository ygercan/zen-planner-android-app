# Özgünleştirme ve Google Play v1.0 Yol Haritası

Aboneliksiz, hesap/giriş gerektirmeyen, %100 cihaz içi (offline-first) çalışan Android-first sakin yaşam planlayıcısı (Global **EN + TR**). Bu yol haritası; mevcut `Zen Planner` tabanını marka, görsel metafor, ekran yerleşimi ve navigasyon açısından tamamen özgünleştirip Google Play v1.0 lansmanına hazırlamak için oluşturulmuştur.

---

## 1. Kilitlenen Ürün Kararları

### Marka ve Paket Kimliği
- **Marka Adı (Ertelendi — Tek Satırdan Değişebilir Yapı):**
  - Yapılan mağaza araştırmasında `"Solis"` adının Google Play'de *Solis: Daily Alignment* (`Solis Pro` paketli) ve *SolisCloud* ile doğrudan çakıştığı görüldü.
  - Nihai marka ve alan adı (`.com` / `.app`) seçimi sonraya bırakıldı; kod tabanında görünür uygulama adı yalnızca `app/src/main/res/values/strings.xml` içindeki `app_name` üzerinden okunur (geçici çalışma adı: **`Gün Akışı`**).
  - Temiz Google Play aday havuzu: `Auroday`, `Solmea`, `Alboris`, `Dawnor` (nihai seçim Faz 4 öncesi alan adı kontrolüyle kesinleştirilir).
- **Hedef Paket Adı (`applicationId` & `namespace`):** Nihai marka seçimine göre `com.ygercan.<marka>` (ör. `com.ygercan.auroday`)
  > **Not:** İlk Google Play yüklemesinden önce kesinleştirilmelidir; uygulama mağazaya yüklendikten sonra `applicationId` bir daha değiştirilemez.
- **Konumlandırma:** *"No subscriptions. No accounts. 100% on your device."* / *"Abonelik yok. Hesap yok. Verilerin %100 cihazında."*

### İmza Görsel Metafor: `DayArcCanvas` (Taşların Yerine)
Mevcut `ZenStonesCanvas` (`app/src/main/java/com/example/ui/components/ZenComponents.kt`) bileşeni ve 5 taşlı uygulama ikonu (`app/src/main/res/drawable/ic_zen_planner_fg_1797118339893.jpg`) tamamen kaldırılır. Yerine:
- **Animasyonlu Güneş & Ay Ufuk Yayı (`DayArcCanvas.kt` / `DayArcHeroSection`):**
  - **Gündüz Penceresi** (varsayılan `06:30–19:30`; Ayarlar'dan kullanıcı tarafından özelleştirilebilir — konum/GPS izni gerektirmez): Hava durumu uygulamalarından ilham alan yarım yay üzerinde Güneş, cihazın yerel saatine göre canlı olarak ilerler. Yay üzerinde gün ışığının sıcak geçişi yer alır; karta dokunularak farklı gün/gece saatleri canlı önizlenebilir.
  - **Gün Batımından Sonra (`19:30–06:30`):** Yay sakin gece moduna geçer; hilal Ay ve parıldayan minimal yıldızlar görünerek gün sonu değerlendirme atmosferi oluşturur.
- **Sıcak Ufuk (Horizon) Renk Paleti (`Theme.kt`):** Mevcut lavanta/mor ağırlıklı tonlar bırakılarak özgün Ufuk kimliğine geçilir:
  - **Açık Mod:** Sıcak kumtaşı zemin (`#FAF6F0`), kehribar/terrakota güneş aksanı, adaçayı yeşili ve yumuşak gök tonları.
  - **Koyu Mod:** Derin gece indigosu zemin (`#0F131D`), ay ışığı gümüşü ve sıcak altın/amber vurgular.
- **Yeni Adaptif Vektör İkon:** Minimalist ufuk yayı üzerinde doğan güneş (`ic_launcher_background.xml` + `ic_launcher_foreground.xml` ve `mipmap-*` PNG'leri).

### Android-First 4 Ana Sekmeli Mimari
Orijinal uygulamanın menü yerleri ve sayfa düzeninden yapısal olarak ayrılmak için `ModulesHubSheet.kt` ("Diğer" çekmecesi) tamamen kaldırılır. 9 modül **4 ana yaşam sekmesi + ortada tek elle `+` Hızlı Ekle** yapısında toplanır:

| Alt Çubuk Sekmesi | İçerdiği Ekranlar (Üst Alt-Sekme / Segmented Tab) | Mevcut Kaynak Dosyalar |
| :--- | :--- | :--- |
| **1. Bugün (`Today`)** | "Önce Sıradaki Aksiyon" odaklı günlük merkez | `ui/screens/TodayScreen.kt` |
| **2. Plan** | **İş Görevleri** + **Takvim** | `ui/screens/WorkScreen.kt`, `ui/screens/CalendarScreen.kt` *(yeni `PlanHubScreen.kt`)* |
| **3. Ritim (`Rhythm`)** | **Alışkanlıklar** + **Spor** + **Bakım** | `ui/screens/HabitsScreen.kt`, `ui/screens/FitnessScreen.kt`, `ui/screens/SelfCareScreen.kt` *(yeni `RhythmHubScreen.kt`)* |
| **4. Kasa (`Vault`)** | **Alışveriş** + **Notlar** + **Finans** | `ui/screens/GroceriesScreen.kt`, `ui/screens/NotesScreen.kt`, `ui/screens/FinanceScreen.kt` *(yeni `VaultHubScreen.kt`)* |

- **Üst Bar Sadeleştirme (`MobileChrome.kt`):** Hızlı tema değiştirme ikonu Ayarlar ekranına taşınır; üst barda yalnızca bağlam/selamlama başlığı, Hatırlatıcılar kısayolu ve Ayarlar ikonu kalır.
- **Yeni "Önce Aksiyon" `TodayScreen.kt` Yerleşimi:**
  1. Kompakt tarih başlığı + açılır/kaydırılır haftalık gün şeridi.
  2. `SolisDayArc` hero kartı (güneş/ay konumu, zamana duyarlı selamlama, günlük denge `%` ve 4 alan mini göstergesi).
  3. **"Şimdi / Sıradaki" Odak Kartı:** En yakın zaman bloğu + en öncelikli 1–3 görev (tek dokunuşla tamamla).
  4. Kompakt tek satır **Su + Ruh Hali** şeridi (iki büyük kare kart yerine).
  5. Birleşik ve filtreli görev listesi (`Tümü | İş | Özel`), ardından Günlük Program, Takipçiler ve (Pro'da isteğe bağlı) Aylık Finans Özeti.

---

## 2. Ücretsiz vs Tek Seferlik Solis Pro (Lifetime Unlock) Matrisi

- **Ürün Kimliği (Play Console):** `solis_pro_lifetime` (Non-consumable tek seferlik satın alma)
- **Hedef Fiyatlandırma:** Global **$4.99** / Türkiye **₺149** — *Abonelik yok, reklam yok.*

| Özellik / Modül | Ücretsiz (Free) | Solis Pro (Tek Seferlik Ömür Boyu) |
| :--- | :--- | :--- |
| **Bugün & `SolisDayArc`** | Tam erişim (günlük denge, şimdi/sıradaki odak, su & ruh hali) | + Gün başı/batımı saatlerini (`dayStartMinutes` / `dayEndMinutes`) özelleştirme |
| **Plan (İş & Takvim)** | Sınırsız görev, devreden aktarımı ve aylık takvim | Sınırsız (ücretsizde tam açık) |
| **Alışveriş** | Sınırsız liste ve ürün | Sınırsız (ücretsizde tam açık) |
| **Alışkanlıklar** | En fazla **3 aktif alışkanlık** | **Sınırsız alışkanlık** + seri rozet kutlamaları |
| **Notlar** | En fazla **3 not sayfası** (varsayılan font) | **Sınırsız not** + tüm font aileleri (Sans/Serif/Mono) |
| **Spor & Bakım** | Kilit önizleme / Pro yükseltme daveti | **Tam erişim** (haftalık spor hedefi, dağılım, rutinler & ürün notları) |
| **Finans** | Kilit önizleme / Pro yükseltme daveti | **Tam erişim** (bütçe, gelir/gider, faturalar, Bugün finans özeti, rapor paylaşımı) |
| **Widget & Bildirimler** | 1 temel ana ekran widget'ı + temel hatırlatıcılar | **Gelişmiş interaktif widget aksiyonları** |
| **Veri & Temalar** | Açık / Koyu / Sistem tema | **JSON Yedekleme & Geri Yükleme** + ekstra Solis renk temaları |

---

## 3. 6 Fazlı Uygulama Yol Haritası

### Faz 1 — Marka Kimliği, Ufuk Paleti, `DayArcCanvas` ve Yeni İkon
**Hedef:** Taş metaforunu, mor/lavanta temayı ve eski `Zen Planner` görsellerini kaldırıp sıcak Ufuk (Horizon) görsel kimliğini ve tek satırdan değişebilen marka altyapısını oturtmak.

- [x] `app/src/main/java/com/example/ui/theme/Theme.kt` dosyasında sıcak kumtaşı (Açık) / gece indigosu (Koyu) Ufuk renk paletini ve modül aksanlarını tanımla; `res/values-night/colors.xml` widget renklerini uyumlu hale getir.
- [x] `app/src/main/java/com/example/model/PlannerModels.kt` ve `PlannerViewModel.kt` içine `dayStartMinutes` (varsayılan `390` → `06:30`) ve `dayEndMinutes` (varsayılan `1170` → `19:30`) alanlarını ve `setDaylightWindow` aksiyonunu ekle.
- [x] `app/src/main/java/com/example/ui/components/ZenComponents.kt` içindeki `ZenStonesCanvas`'ı kaldır; `DayArcCanvas.kt` içinde yerel saate duyarlı animasyonlu **`DayArcHeroSection`** (gündüz yarım yayda hareket eden güneş, gün batımı sonrası hilal ay & parıldayan yıldızlar, dokunarak saat önizleme) bileşenini geliştir ve `TodayScreen.kt` ile `SettingsScreen.kt` içine bağla.
- [x] Sabit `"Zen Planner"` metinlerini koddan ayırıp `res/values/strings.xml` (`app_name = "Gün Akışı"`) ve dinamik gün selamlamasına bağla.
- [x] `app/src/main/res/drawable/ic_zen_planner_fg_1797118339893.jpg` dosyasını sil; yeni minimalist ufuk yayı + doğan güneş vektör adaptif ikonunu (`ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `mipmap-*` PNG'ler) üret; kullanılmayan `public/` klasörünü temizle.
- [x] **Doğrulama:** XML kaynakları (25 dosya), ikon PNG görselleri, sıfır eski referans taraması ve Kotlin sembol/tip uyumu statik olarak doğrulandı *(not: çevrimdışı VM nedeniyle yerel `./gradlew assembleDebug` internet erişimi gerektirdiğinden APK derlemesi push sonrası GitHub Actions CI üzerinde doğrulanacak)*.

---

### Faz 2 — 4 Ana Sekmeli Navigasyon & "Önce Aksiyon" Bugün Ekranı
**Hedef:** Orijinal ekran yerleşimi ve menü yapısından tamamen kopan, tek elle rahat kullanılan Android-first akışı kurmak.

- [x] `app/src/main/java/com/example/ui/components/ModulesHubSheet.kt` ("Diğer" çekmecesi) dosyasını kaldır ve `MainActivity.kt` içindeki bağlantılarını temizle.
- [x] `app/src/main/java/com/example/ui/components/MobileChrome.kt` dosyasında 4 ana sekme (`Bugün`, `Plan`, `Ritim`, `Kasa`) + ortalanmış `+` Hızlı Ekle alt barını kur; üst barı sadeleştir (tema döngüsü ikonunu Ayarlar'a taşı).
- [x] Yeni hub ekranlarını oluştur:
  - `PlanHubScreen.kt` → `WorkScreen` + `CalendarScreen` üst sekme geçişi.
  - `RhythmHubScreen.kt` → `HabitsScreen` + `FitnessScreen` + `SelfCareScreen` üst sekme geçişi.
  - `VaultHubScreen.kt` → `GroceriesScreen` + `NotesScreen` + `FinanceScreen` üst sekme geçişi.
- [x] `app/src/main/java/com/example/ui/screens/TodayScreen.kt` ekranını "Önce Sıradaki Aksiyon" düzenine göre yeniden yaz (tam genişlik gömülü `DayArcHeroSection` → kompakt hafta şeridi → **"Şimdi / Sıradaki" Odak Kartı** → kompakt tek kart Su + Ruh Hali şeridi → filtreli birleşik görevler `Tümü | İş | Özel` → Program → Takipçiler → opsiyonel Finans Özeti).
- [x] `app/src/main/java/com/example/ui/screens/SettingsScreen.kt` ekranını yeni navigasyona ve `dayStartMinutes` / `dayEndMinutes` ayarlarına göre sadeleştir (eski alt bar modül sabitleme karmaşasını kaldır).
- [x] `app/src/main/java/com/example/data/PlannerRepository.kt` içinde depolama dosyasını `zen-planner-v1.json` → `gun-akisi-v1.json` dosya adına geçir; eski `zen-planner-v1.json` / `.bak` varsa otomatik okuyup migrate et ve eski JSON yedek dosyalarının `importJson` ile geri yüklenebilir kalmasını sağla.
- [x] **Doğrulama:** Sıfır eski referans taraması, 4-hub/Today/Repository sembol bağlantıları ve Kotlin sözdizimi/parantez dengesi statik olarak doğrulandı *(not: çevrimdışı VM nedeniyle `./gradlew assembleDebug` APK derlemesi push/merge sonrası GitHub Actions CI üzerinde doğrulanacak)*.

---

### Faz 3 — Global EN + TR Yerelleştirme & Çoklu Para Birimi
**Hedef:** Uygulamayı varsayılan İngilizce + tam Türkçe desteğiyle global mağazaya hazır hale getirmek.

- [x] `app/src/main/res/values/strings.xml` dosyasını **İngilizce (varsayılan)** hale getir; `app/src/main/res/values-tr/strings.xml` dosyasını **Türkçe** olarak oluştur.
- [x] `app/src/main/java/com/example/model/PlannerModels.kt` içindeki enum'ların serileştirilen adlarını koru (gerekirse `@SerialName` ekle), UI'da görünen `.label` string'lerini `@StringRes` kimliklerine taşı.
- [x] `app/src/main/java/com/example/util/DateUtils.kt` içinde sabit `DAYS_SHORT_TR`, `DAYS_FULL_TR`, `MONTHS_SHORT_TR`, `MONTHS_FULL_TR` listelerini `java.time` / `Locale` tabanlı yerelleştirilmiş tarih biçimlendirmeye dönüştür.
- [x] `app/src/main/java/com/example/util/CurrencyUtils.kt` içindeki sabit `₺` formatını kaldır; `PlannerState` üzerine seçilebilir para birimi (`TRY`, `USD`, `EUR`, `GBP` — ilk açılışta cihaz locale'ine göre otomatik varsayılan) ekle.
- [x] Tüm ekranlar (`ui/screens/*.kt`), bileşenler (`ui/components/*.kt`), bildirimler (`notifications/*.kt`) ve widget (`widget/ZenQuickWidgetProvider.kt`) metinlerini `stringResource` / `context.getString` üzerinden oku; `SettingsScreen` içine uygulama içi dil seçici (`Sistem / English / Türkçe`) ekle.
- [x] **Ek UX İyileştirmeleri (Tek El & Sezgisel Kullanım):**
  - `Plan` sekmesi altındaki `İş` (`WorkScreen`) sekmesini birleşik **Görevler / Tasks** ekranına (`Tümü | İş | Özel` kategori filtresi + `Seçili Gün | Bu Hafta`) dönüştür.
  - Tüm `ModalBottomSheet` pencerelerini tam yükseklik (`skipPartiallyExpanded = true`), koyu scrim, kaydırılabilir gövde ve sabit alt aksiyon footer'ı ile %40 kırpılmadan kurtar; modallar/kutlama açıkken ana ekrana `10.dp` animasyonlu arka plan bulanıklığı ekle.
  - `QuickAddSheet` içine hazır hızlı seçim çipleri (Görev, Program, Alışkanlık, Spor, Bakım, Not, Para birimi tutarları) ve **tek dokunuşta anında sepete eklenen Market temel listesi** (pencereyi kapatmadan) ekle.
  - Modal üstüne modal açan `AlertDialog` yapılarını kaldır (`RemindersSheet` satır içi saat stepper'ı, `FinanceScreen` satır içi bütçe/hedef düzenleyici).
- [x] **Doğrulama:** EN/TR XML çift yönlü anahtar & yer tutucu tutarlılığı, sıfır eski Türkçe/TRY/AlertDialog taraması, `ModalBottomSheet` ayarları ve Kotlin sözdizimi/import uyumu statik Python denetimiyle doğrulandı *(not: çevrimdışı VM nedeniyle yerel `./gradlew lintDebug` çalıştırılamadığı için derleme/lint push/merge sonrası GitHub Actions CI üzerinde doğrulanacak)*.

---

### Faz 3.5 — Çekirdek Odak, Yüzdeye Duyarlı İnteraktif Hero & Takvim/Hatırlatma Güçlendirmesi
**Hedef:** Günlük kullanım alışkanlığını çekirdek 4 modüle odaklayıp gökyüzü animasyonunu iptal ederek yüzdeye duyarlı interaktif hero ve zaman ayarlı takvim etkinliklerini devreye almak.

- [x] **Yüzdeye Duyarlı Yeni Hero (`DayProgressHero.kt`):** `DayArcCanvas.kt` kaldırıldı; sekme değişiminde sıfırdan oynamayan, yalnızca tamamlanma yüzdesi (`%0 → %100`) değiştikçe rengi/ışığı/katman doluluğu canlanan, çekirdek modül sayaçlarına dokunulabilir erişim veren ve sıradaki hatırlatmayı gösteren yeni hero kartı eklendi.
- [x] **Varsayılan Çekirdek 4 Modül (`SeedData.kt`, `PlannerRepository.kt`, `SettingsScreen.kt`):** İlk kurulumda ve tek seferlik veri kayıpsız geçişte (`coreModulesMigrated`) yalnızca **Bugün, Görevler, Takvim, Alışkanlıklar** açık gelir *(alt bar otomatik 3 sade sekmeye iner)*; diğer 5 modül (`Spor, Bakım, Market, Notlar, Finans`) Ayarlar → Modüller'deki **Çekirdek Mod (4) / Tüm Modüller** geçişiyle geri açılabilir.
- [x] **Doğru Günlük Yüzde Hesabı (`PlannerViewModel.kt`, `ZenQuickWidgetProvider.kt`):** `dailyPct` yalnızca açık ve verisi olan modüllerden hesaplanır; widget yüzde hesabı uygulama ile eşitlendi ve 24 saat içindeki sıradaki hatırlatmayı özet satırında gösterir.
- [x] **Zaman Ayarlı Takvim Etkinlikleri (`PlannerModels.kt`, `ReminderNotificationHelper.kt`, `ReminderReceiver.kt`, `CalendarScreen.kt`, `QuickAddSheet.kt`, `ItemActionSheet.kt`, `RemindersSheet.kt`, `TodayScreen.kt`):** Etkinliklere isteğe bağlı `reminderTime` eklendi; gelecek tarih/saatli etkinlikler gerçek alarm planlar (*15 dk erteleme + uygulamayı açma*), `CalendarScreen` ve `TodayScreen` odak kartında görünür, dokunarak düzenlenebilir.
- [x] **Ayarlar & Kaynak Temizliği:** Kullanılmayan gün doğumu/batımı ayarları ve `arc_*` string'leri temizlendi; `settings_goal_fitness` ve `settings_finance_today_*` ilgili modül kapalıyken gizlenir.
- [x] **Doğrulama:** EN/TR XML anahtar & yer tutucu uyumu, `R.string`/`@string` çözümlemesi, Compose kapsam/import/parantez dengesi, sıfır `DayArcCanvas`/`AlertDialog` taraması ve 4/4 `ModalBottomSheet` kontrolü statik Python denetimiyle doğrulandı *(not: çevrimdışı VM nedeniyle yerel `./gradlew lintDebug` çalıştırılamadığı için derleme/APK kontrolü PR #6 sonrası GitHub Actions CI üzerinde doğrulanacak)*.

---

### Faz 4 — Google Play Teknik Uyumluluk, Paket Adı & Flavor Altyapısı (`sideload` vs `play`)
**Hedef:** Marka ve kesin paket adı netleştiğinde, telefonundaki tek tıkla GitHub APK güncelleyici iş akışını `sideload` flavor'ında korurken Google Play politikalarına %100 uyumlu ve temiz imzalı `playRelease` `.aab` üretmek. *(Not: Paket adı / `applicationId` ürün günlük kullanımda içine sinip isim kesinleşene kadar kilitlenmeyecek.)*

- [ ] `app/build.gradle.kts` içinde `namespace` ve `applicationId` değerlerini kesinleşen marka paket adına (`com.ygercan.<marka>`) güncelle; Kotlin paket yapısını düzenle.
- [ ] `flavorDimensions += "distribution"` altında iki product flavor tanımla:
  - **`sideload` flavor:** Mevcut `REQUEST_INSTALL_PACKAGES` izni, `AppUpdateManager`, `UpdateInstallReceiver`, `UpdateSheet` ve `SettingsScreen` güncelleyici kartını korur (`applicationIdSuffix ".dev"` ile Play sürümüyle yan yana kurulabilir).
  - **`play` flavor:** `REQUEST_INSTALL_PACKAGES` izni, `UpdateInstallReceiver` ve GitHub self-updater kodlarını tamamen dışarıda bırakır (`src/play/` no-op güncelleyici sağlarken `src/sideload/` tam güncelleyiciyi içerir).
- [ ] `SCHEDULE_EXACT_ALARM` kullanımı için `notifications/ReminderNotificationHelper.kt` içinde Android 14+ izin yoksa sessizce inexact alarma düşen (graceful fallback) akışı doğrula.
- [ ] `app/build.gradle.kts` release yapılandırmasını güncelle: `debug.keystore` yerine ortam değişkeni / `keystore.properties` tabanlı **upload keystore**, `isMinifyEnabled = true`, `isShrinkResources = true`.
- [ ] `app/proguard-rules.pro` içine `kotlinx.serialization` ve Google Play Billing için gerekli `-keep` kurallarını ekle.
- [ ] `.github/workflows/release.yml` iş akışını `sideloadRelease` `.apk` (telefon testi için tek tık güncelleme) ve `playRelease` imzalı `.aab` (Play Store için) üretecek şekilde güncelle.
- [ ] **Doğrulama:** `./gradlew bundlePlayRelease` ve `./gradlew assembleSideloadRelease` hatasız geçmeli; `playRelease` birleştirilmiş manifesti (`merged-manifest`) içinde `REQUEST_INSTALL_PACKAGES` bulunmadığı doğrulanmalı; R8 minify açık release build üzerinde JSON kaydetme/yükleme ve widget çalıştığı test edilmeli.

---

### Faz 5 — Google Play Billing v7 (Tek Seferlik Pro Kilidi — Çekirdekte Derinlik)
**Hedef:** Temel Takvim/Görev/Hatırlatma/Alışkanlık deneyimini ücretsiz bırakıp gelişmiş çekirdek derinlik ve isteğe bağlı modüllerde güvenilir, offline önbellekli tek seferlik satın alma akışı kurmak.

- [ ] `gradle/libs.versions.toml` ve `app/build.gradle.kts` içine `com.android.billingclient:billing-ktx` (v7.x) bağımlılığını ekle.
- [ ] Yeni billing yöneticisi ve `billing/ProGate.kt` katmanlarını oluştur (tek seferlik `*_pro_lifetime` sorgulama, `launchBillingFlow`, zorunlu **`acknowledgePurchase`**, açılışta `queryPurchasesAsync`, yerelde güvenli önbellek ile offline Pro doğrulaması ve **"Satın Almayı Geri Yükle / Restore Purchases"**).
- [ ] Sakin, baskısız Pro paywall ekranı (Free vs Lifetime karşılaştırması, lokalize Play fiyatı, Tek Seferlik Satın Al ve Geri Yükle butonları) oluştur.
- [ ] Ücretsiz/Pro sınırlarını ilgili ekranlara ve action'lara bağla (**Seçenek 1 — Çekirdekte derinlik**):
  - Temel Takvim, Görevler, zaman ayarlı hatırlatmalar ve ilk 3 Alışkanlık **%100 ücretsiz**.
  - **Pro:** Gelişmiş / tekrarlayan hatırlatma kuralları, gelişmiş widget'lar, `>3` alışkanlık, JSON Yedekleme/Geri Yükleme, ekstra temalar ve isteğe bağlı modüller (`Spor, Bakım, Finans, Market, Notlar`).
- [ ] **Doğrulama:** `ProGate` ve faturalandırma durum geçişleri için birim testleri yazılmalı; Play Console **License Testing** ile satın alma, `acknowledgePurchase`, silip yeniden yükleme ve "Restore Purchases" senaryoları test edilmeli.

---

### Faz 6 — Mağaza Hazırlığı, Kapalı Test (12 Testçi × 14 Gün) & v1.0 Lansman
**Hedef:** Mağaza varlıklarını tamamlayıp zorunlu kapalı test sürecini geçmek ve v1.0'ı yayına almak.

- [ ] **Gizlilik Politikası (`docs/privacy-policy.html`):** EN + TR iki dilli gizlilik politikası sayfasını hazırla ve GitHub Pages üzerinden yayınla (*"Hiçbir kişisel veri sunucuya gönderilmez, tüm veriler cihaz içinde saklanır"*).
- [ ] **Mağaza Varlıkları & Metinler (EN + TR):**
  - 512×512 yüksek çözünürlüklü mağaza ikonu
  - 1024×500 Feature Graphic (İnteraktif günlük ilerleme hero'su & Takvim/Hatırlatma vurgusu)
  - En az 4'er adet EN ve TR telefon ekran görüntüsü (`Bugün / İlerleme Hero`, `Takvim & Hatırlatıcılar`, `Görevler`, `Ritim` + `Widget`)
  - Kısa ve uzun mağaza açıklamaları (EN + TR)
- [ ] **Google Play Console Kurulumu:**
  - `$25` geliştirici hesabı doğrulaması ve uygulama kaydı
  - App Content → **Data Safety** ("No data collected / shared"), **IARC** yaş derecelendirmesi, Hedef Kitle
  - Monetization → **In-app products** altında kesinleşen tek seferlik Pro ürününü (`$4.99` / `₺149`) aktifleştirme
- [ ] **Kapalı Test (Closed Testing):** `.aab` yüklemesi, en az **12 testçi × 14 gün** kesintisiz katılım takibi, Android Vitals çökme/ANR kontrolü.
- [ ] **Üretim (Production) v1.0 Lansmanı & Vergi Teyidi:** Production incelemesine gönderim; ilk gelir akışı öncesi GVK 20/B (%15 istisna hesabı) ve 4/a–Bağ-Kur durumunun bir mali müşavir ile 5 dakika teyit edilmesi.

---

## 4. Dikkat Edilmesi Gereken Kritik Tuzaklar (Pitfalls)

1. **`applicationId` geri dönülmezdir:** Play Console'a ilk `.aab` yüklendiği anda `applicationId` kilitlenir. Bu yüzden marka adı netleşip Faz 4 tamamlanmadan Play Console'a APK/AAB yükleme.
2. **`REQUEST_INSTALL_PACKAGES` otomatik ret sebebidir:** Mevcut `AppUpdateManager.kt` ve manifestteki paket yükleme izni Google Play botları tarafından doğrudan reddedilir; Play sürümünde kesinlikle yer almamalı.
3. **`kotlinx.serialization` enum kırılmaları:** `PlannerModels.kt` içindeki enum adları (`WORK`, `KUVVET`, `MAAS`, vb.) değiştirilirse kullanıcıların mevcut JSON verileri ve eski yedekleri bozulur. Görünen metinleri `@StringRes` ile ayır, serileştirilen enum adlarını veya `@SerialName` etiketlerini olduğu gibi koru.
4. **`acknowledgePurchase` atlanırsa otomatik iade olur:** Google Play Billing v7'de tek seferlik satın almalar 3 gün içinde `acknowledgePurchase` ile onaylanmazsa Google ödemeyi kullanıcıya otomatik iade eder.
5. **Sabit `₺` formatı global deneyimi bozar:** Faz 3'te çözüldü; cihaz locale'ine göre varsayılan seçilen ve Ayarlar'dan değiştirilebilen para birimi (`TRY / USD / EUR / GBP`) korunmalıdır.
