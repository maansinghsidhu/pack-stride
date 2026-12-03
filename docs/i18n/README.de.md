# PackStride (`io.appfactory.packstride`)

> **Ultraleicht-Trekking- und Reise-Gewichtsrechner, Handgepäck-Prüfer und smarte Packmatrix — 100 % offline, Open Source und werbefrei.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-teal.svg)](../../LICENSE)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-brightgreen.svg)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS-Zero%20Trackers-0F766E.svg)](../../app/src/foss/)

## Highlights

PackStride ersetzt unhandliche Tabellen und cloud-abhängige Planer durch eine native Android-App im **Topografischer-Alpinführer**-Design mit Kotlin, Jetpack Compose, Material 3, Room, DataStore und Jetpack Glance.

### Gratis-Tarif (100 % Offline, Keine Werbung)
- **Haupt-Ausrüstungslager**: Wiederverwendbare Bibliothek mit `g`, `oz`, `lb` und `kg`, Marke/Notizen, Favoriten und Klassifizierung (**Basis / Am Körper / Verbrauch**).
- **Kategorie-Gewichtsmatrix**: Interaktives gestapeltes Canvas-Balkendiagramm für **Basisgewicht**, **Rucksackgewicht** und **Gesamtgewicht** in Echtzeit.
- **Unbegrenzte Packlisten**: Fortschrittsring, Mengenregler, Filter und Sofort-Vorlagen (*3-Jahreszeiten-Übernachtung*, *Wochenend-Handgepäck*, *Digital-Nomad-Tech-Kit*).
- **Offline-Exporte**: Markdown- und Klartext-Export mit einem Tipp + vollständiges JSON-Backup.
- **Native Android-Features**: Größenveränderbares **Jetpack-Glance-Widget** + **App-Shortcuts** (*Neue Tour*, *Ausrüstung +*) + Share-In CSV-Empfänger.

### Pro-Feldwerkzeuge (lokal über Tarif & Preise testbar)
- **Handgepäck- & Aufgabegepäck-Prüfer**: Sofort-Check über **42+ globale Airlines** (Lufthansa, Ryanair, Emirates, Singapore Airlines, Delta, United, ANA, Qantas usw.) mit Einsparvorschlägen.
- **Kit A vs. Kit B Simulator**: Vergleiche leichtere Upgrades und berechne exakte Gramm/Unzen und `%` Ersparnis.
- **Gruppen-Ausrüstungsaufteilung**: Teile Zelte, Kocher und Erste-Hilfe-Sets mit deterministischem Auto-Balancer auf.
- **LighterPack CSV & Visuelle Manifeste**: RFC-4180-CSV Import/Export sowie Offline-**PNG**-Raster und **PDF**-Manifeste.

## Dual-Flavor-Architektur & Datenschutz

PackStride trennt Open-Source-Privatsphäre strikt von optionaler Cloud-Synchronisation:

| Aspekt | `foss`-Flavor (F-Droid, IzzyOnDroid, GitHub) | `play`-Flavor (Google-Play-Edition) |
| :--- | :--- | :--- |
| **Internet & Netzwerk** | **100 % Offline** — keine Internet-Berechtigung im Manifest. | Optionale Verbindung für manuelle Cloud-Sicherung und optionalen Login. |
| **Telemetrie & Tracker** | **Null** Analyse-, Tracking- oder Werbe-Bibliotheken. | **Null** Tracker oder Werbenetzwerke. |
| **Cloud-Backup & Konto** | Keins (nur lokaler JSON-Export/-Import). | Optionaler Google-/E-Mail-Login mit isoliertem Firestore-Bereich. |
| **Tarife** | Kostenloser Open-Source-Build mit integriertem Pro-Vorschauschalter. | Optionale Play-Billing-Unterstützung mit integriertem Pro-Vorschauschalter. |

## Aus dem Quellcode bauen & prüfen

Erfordert **JDK 17** und Android SDK (API 35).

```bash
./gradlew assembleFossDebug
./gradlew assembleFossRelease
./gradlew spotlessCheck detekt testFossDebugUnitTest
```

## Lizenz

Lizenziert unter der [Apache License 2.0](../../LICENSE).
