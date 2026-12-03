# PackStride (`io.appfactory.packstride`)

> **Calcolatore di peso attrezzatura ultraleggera per trekking e viaggi, validatore bagaglio a mano e matrice intelligente — 100% offline, open source e zero pubblicità.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-teal.svg)](../../LICENSE)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-brightgreen.svg)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS-Zero%20Trackers-0F766E.svg)](../../app/src/foss/)

## Caratteristiche principali

PackStride sostituisce fogli di calcolo macchinosi e pianificatori dipendenti dal cloud con un'app Android nativa in stile **Guida Alpina Topografica**, costruita con Kotlin, Jetpack Compose, Material 3, Room, DataStore e Jetpack Glance.

### Livello Gratuito (100% Offline, Zero Pubblicità)
- **Deposito attrezzatura principale**: libreria riutilizzabile con conversioni `g`, `oz`, `lb` e `kg`, marca/note, preferiti e classificazione **Base / Indossato / Consumabile**.
- **Matrice pesi per categoria**: grafico Canvas a barre impilate che calcola in tempo reale **Peso Base**, **Totale Zaino** e **Peso Totale**.
- **Checklist illimitate**: anello di avanzamento tattile, selettori di quantità, filtri e modelli pronti (*Escursione 1 notte*, *Weekend in cabina*, *Kit nomade digitale*).
- **Esportazioni offline**: liste condivisibili in Markdown e testo semplice + backup/ripristino JSON completo.
- **Funzioni native Android**: **Widget Jetpack Glance** ridimensionabile + **Scorciatoie app** (*Nuovo viaggio*, *Aggiungi*) + ricezione testo/CSV.

### Strumenti Pro da Campo (testabili localmente in Gestisci piano)
- **Validatore bagaglio a mano e stiva**: controlli istantanei su **42+ compagnie aeree globali** (Lufthansa, Ryanair, Emirates, Singapore Airlines, Delta, United, ANA, Qantas, ecc.) con suggerimenti di riduzione.
- **Simulatore Kit A vs Kit B**: attiva upgrade più leggeri per misurare grammi/oz e `%` di peso base risparmiato.
- **Divisione attrezzatura di gruppo**: assegna tende, fornelli e kit medici tra escursionisti con bilanciamento automatico.
- **CSV LighterPack e manifesti visivi**: import/export CSV RFC 4180 e creazione offline di manifesti **PNG** e **PDF**.

## Architettura Dual-Flavor e Privacy

PackStride separa rigorosamente la privacy open-source dalla sincronizzazione cloud opzionale:

| Aspetto | Variante `foss` (F-Droid, IzzyOnDroid, GitHub) | Variante `play` (Edizione Google Play) |
| :--- | :--- | :--- |
| **Internet e rete** | **100% Offline** — permesso internet completamente assente dal manifest. | Connessione opzionale per sincronizzazione cloud e accesso Google facoltativo. |
| **Telemetria e tracker** | **Zero** librerie di analisi, tracciamento o pubblicità. | **Zero** tracker o reti pubblicitarie. |
| **Backup cloud e account** | Nessuno (solo esportazione/importazione JSON locale). | Accesso Google/e-mail opzionale con database Firestore isolato. |
| **Piani** | Build open-source gratuita con selettore Anteprima Pro integrato. | Supporto opzionale a Google Play Billing con selettore Anteprima Pro integrato. |

## Compila e Verifica dal Sorgente

Richiede **JDK 17** e Android SDK (API 35).

```bash
./gradlew assembleFossDebug
./gradlew assembleFossRelease
./gradlew spotlessCheck detekt testFossDebugUnitTest
```

## Licenza

Rilasciato sotto [Licenza Apache 2.0](../../LICENSE).
