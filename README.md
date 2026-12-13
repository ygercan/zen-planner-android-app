# Zen Planner (Android)

**Zen Planner — Kişisel Yaşam Merkezi**, günlük odak, görevler, takvim, alışveriş, kişisel bakım, spor, alışkanlıklar, notlar ve finans yönetimini tek sakin arayüzde birleştiren yerel bir Android (Kotlin & Jetpack Compose) uygulamasıdır.

## Özellikler

- **Bugün (Odak Özeti):** Haftalık gün şeridi, animasyonlu Zen taşları denge göstergesi, kategori bazlı ilerleme çubukları, iş ve özel görevler, günlük program, su & enerji takibi, yaklaşan etkinlikler ve isteğe bağlı finans özeti.
- **İş:** Gün/Hafta görünümleri, öncelik etiketleri, diğer günlere planlananlar ve devreden görevleri bugüne aktarma.
- **Takvim:** Aylık takvim ızgarası, kategori renkli etkinlik noktaları, seçili gün listesi ve ayın öne çıkanları.
- **Alışveriş:** Haftalık Market ve Temel Ev İhtiyaçları listeleri, kategori filtreleme ve düzenleme.
- **Bakım:** Sabah, Akşam ve Ekstra bakım rutinleri ile aktif ürün rafı.
- **Spor:** Haftalık hedef özeti, Kuvvet/Kardiyo/Mobilite dağılım çubuğu, antrenman kaydı ve aylık antrenman günleri takvimi.
- **Alışkanlıklar:** 7 günlük etkileşimli alışkanlık zinciri ve seri takibi.
- **Notlar:** Çoklu not sayfası, yazı tipi seçimi (Sans/Serif/Mono), hızlı liste/görev/alıntı ekleme ve kelime sayacı.
- **Finans:** Aylık/Haftalık bütçe takibi, gelir/gider kayıtları, kategori dağılımı, aylık faturalar ve paylaşılabilir finans raporu.
- **Ayarlar & Yedekleme:** Modül açma/kapama ve sıralama, Sistem/Açık/Koyu tema, günlük hedefler ve JSON yedek paylaşma/geri yükleme.

## Teknik Yapı

- **Dil & UI:** Kotlin, Jetpack Compose, Material Design 3
- **Mimari:** MVVM (`ViewModel` + `StateFlow`)
- **Depolama:** Cihaz içi yerel JSON deposu (`kotlinx.serialization`)
