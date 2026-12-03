# PackStride (`io.appfactory.packstride`)

> **Ultra hafif seyahat ve doğa yürüyüşü ekipman ağırlığı hesaplayıcı, kabin bagajı doğrulayıcı ve akıllı paketleme matrisi — %100 çevrimdışı, açık kaynak ve reklamsız.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-teal.svg)](../../LICENSE)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-brightgreen.svg)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS-Zero%20Trackers-0F766E.svg)](../../app/src/foss/)

## Öne Çıkanlar

PackStride, hantal tabloları ve buluta bağımlı planlayıcıları Kotlin, Jetpack Compose, Material 3, Room, DataStore ve Jetpack Glance ile geliştirilen **Topografik Alpin Saha Rehberi** yerel Android uygulamasıyla değiştirir.

### Ücretsiz Katman (%100 Çevrimdışı, Sıfır Reklam)
- **Ana Ekipman Deposu**: `g`, `oz`, `lb` ve `kg` dönüşümleri, marka/notlar, favoriler ve **Temel / Üstte / Tüketilen** sınıflandırması.
- **Kategori Ağırlık Matrisi**: Gerçek zamanlı **Temel Ağırlık**, **Çanta Toplamı** ve **Tüm Ağırlık** hesaplayan etkileşimli yığılmış çubuk grafik.
- **Sınırsız Gezi Listesi**: İlerleme halkası, adet artırıcı, filtreler ve anında şablonlar (*3 Mevsim Geceleme*, *Hafta Sonu Kabin*, *Dijital Göçebe Kiti*).
- **Çevrimdışı Dışa Aktarım**: Tek dokunuşla Markdown ve düz metin paylaşımı + tam JSON yedekleme/geri yükleme.
- **Yerel Android Özellikleri**: Yeniden boyutlandırılabilir **Jetpack Glance Widget** + **Uygulama Kısayolları** + CSV paylaşım alıcısı.

### Pro Saha Araçları (Plan Yönetimi üzerinden yerel test)
- **Havayolu Bagaj Doğrulayıcı**: **42+ küresel havayolunda** anında sınır kontrolü ve hafifletme önerileri.
- **Kit A vs. Kit B Simülatörü**: Daha hafif ekipman yükseltmelerini değiştirerek gram/ons ve `%` tasarrufunu ölçün.
- **Çok Kişili Grup Paylaşımı**: Ortak çadır, ocak ve ilk yardım kitini yürüyüşçülere deterministik otomatik dengelemeyle dağıtın.
- **LighterPack CSV & Görsel Manifestolar**: RFC 4180 CSV içe/dışa aktarım ve çevrimdışı **PNG** ile **PDF** manifestolar.

## Çift Varyantlı Mimari & Gizlilik

PackStride, açık kaynak gizliliğini isteğe bağlı bulut eşitlemesinden kesin olarak ayırır:

| Özellik | `foss` Varyantı (F-Droid, IzzyOnDroid, GitHub) | `play` Varyantı (Google Play Sürümü) |
| :--- | :--- | :--- |
| **İnternet & Ağ** | **%100 Çevrimdışı** — bildirim dosyasında internet izni yoktur. | Kullanıcı tarafından başlatılan bulut eşitlemesi için isteğe bağlı bağlantı. |
| **Telemetri & İzleyiciler** | **Sıfır** analiz, izleme veya reklam kütüphanesi. | **Sıfır** izleyici veya reklam ağı. |
| **Bulut Yedekleme & Hesap** | Yok (yalnızca yerel JSON dışa/içe aktarma). | Yalıtılmış Firestore alanıyla isteğe bağlı Google/E-posta girişi. |
| **Planlar** | Yerleşik Pro Önizleme anahtarıyla %100 ücretsiz açık kaynak derleme. | Yerleşik Pro Önizleme anahtarıyla isteğe bağlı Google Play Faturalandırma desteği. |

## Kaynaktan Derle ve Doğrula

**JDK 17** ve Android SDK (API 35) gerektirir.

```bash
./gradlew assembleFossDebug
./gradlew assembleFossRelease
./gradlew spotlessCheck detekt testFossDebugUnitTest
```

## Lisans

[Apache License 2.0](../../LICENSE) altında lisanslanmıştır.
