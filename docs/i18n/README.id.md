# PackStride (`io.appfactory.packstride`)

> **Kalkulator berat perlengkapan hiking & perjalanan ultralight, validator bagasi kabin, dan matriks pengepakan cerdas — 100% offline, sumber terbuka, tanpa iklan.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-teal.svg)](../../LICENSE)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-brightgreen.svg)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS-Zero%20Trackers-0F766E.svg)](../../app/src/foss/)

## Sorotan Utama

PackStride menggantikan spreadsheet rumit dengan aplikasi Android asli bergaya **Panduan Lapangan Alpin Topografis** yang dibangun memakai Kotlin, Jetpack Compose, Material 3, Room, DataStore, dan Jetpack Glance.

### Paket Gratis (100% Offline, Tanpa Iklan)
- **Loker Perlengkapan Utama**: pustaka peralatan yang mendukung konversi `g`, `oz`, `lb`, `kg`, merek/catatan, favorit, dan klasifikasi **Dasar / Dipakai / Habis Pakai**.
- **Matriks Berat Kategori**: grafik batang bertumpuk Canvas interaktif untuk menghitung **Berat Dasar**, **Total Tas**, dan **Berat Keseluruhan** secara real time.
- **Daftar Perjalanan Tanpa Batas**: cincin progres, tombol jumlah, filter kategori, dan templat awal (*Pendakian 1 Malam*, *Kabin Akhir Pekan*, *Kit Digital Nomad*).
- **Ekspor Offline**: bagikan daftar Markdown dan teks biasa satu ketukan + cadangan/pulihkan JSON penuh.
- **Fitur Asli Android**: **Widget Jetpack Glance** + **Pintasan Aplikasi** + penerima teks/CSV.

### Alat Pro Lapangan (Uji Lokal di Kelola Paket)
- **Validator Bagasi Maskapai**: cek instan di **42+ maskapai global** (Lufthansa, Ryanair, Emirates, Singapore Airlines, Delta, United, ANA, Qantas, dll.) dengan saran pemangkasan berat.
- **Simulator Kit A vs. Kit B**: aktifkan peningkatan perlengkapan untuk mengukur penghematan gram/oz dan `%` secara akurat.
- **Pembagian Perlengkapan Grup**: bagi tenda, kompor, dan P3K antar pendaki dengan penyeimbang beban otomatis.
- **CSV LighterPack & Manifes Visual**: impor/ekspor CSV RFC 4180 serta manifes **PNG** dan **PDF** offline.

## Arsitektur Dual-Flavor & Privasi

PackStride memisahkan privasi sumber terbuka secara ketat dari sinkronisasi cloud opsional:

| Aspek | Varian `foss` (F-Droid, IzzyOnDroid, GitHub) | Varian `play` (Edisi Google Play) |
| :--- | :--- | :--- |
| **Internet & Jaringan** | **100% Offline** — izin internet sama sekali tidak ada di manifes. | Koneksi opsional untuk sinkronisasi cloud atas permintaan pengguna. |
| **Telemetri & Pelacak** | **Nol** pustaka analitik, pelacakan, atau iklan. | **Nol** pelacak atau jaringan iklan. |
| **Cadangan Cloud & Akun** | Tidak ada (hanya ekspor/impor JSON lokal). | Login Google/email opsional dengan ruang Firestore terisolasi. |
| **Paket** | Build sumber terbuka gratis dengan pengalih Pratinjau Pro. | Dukungan Google Play Billing opsional dengan pengalih Pratinjau Pro. |

## Bangun & Verifikasi dari Sumber

Memerlukan **JDK 17** dan Android SDK (API 35).

```bash
./gradlew assembleFossDebug
./gradlew assembleFossRelease
./gradlew spotlessCheck detekt testFossDebugUnitTest
```

## Lisensi

Dilisensikan di bawah [Apache License 2.0](../../LICENSE).
