# PackStride (`io.appfactory.packstride`)

> **Calculateur de poids d'équipement ultraléger de randonnée et voyage, validateur de bagage cabine et matrice intelligente — 100 % hors ligne, open source et sans pub.**

> **Langues:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-teal.svg)](../../LICENSE)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-brightgreen.svg)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS-Zero%20Trackers-0F766E.svg)](../../app/src/foss/)

## Points forts

PackStride remplace les tableurs lourds et outils cloud par une application Android native au style **Guide Alpin Topographique**, développée en Kotlin, Jetpack Compose, Material 3, Room, DataStore et Jetpack Glance.

### Offre Gratuite (100 % Hors Ligne, Zéro Pub)
- **Casier matériel principal** : bibliothèque réutilisable avec conversions `g`, `oz`, `lb` et `kg`, marque/notes, favoris et classification **Base / Porté / Consommable**.
- **Matrice de poids par catégorie** : graphique Canvas en barres empilées calculant **Poids de base**, **Total sac** et **Poids total** en temps réel.
- **Listes de voyage illimitées** : anneau de progression, compteurs de quantité, filtres et modèles prêts à l'emploi (*Bivouac 1 nuit*, *Week-end cabine*, *Kit tech nomade*).
- **Exports hors ligne** : partage en Markdown et texte brut en un geste + sauvegarde/restauration JSON complète.
- **Atouts natifs Android** : **Widget Jetpack Glance** redimensionnable + **Raccourcis d'application** (*Nouveau voyage*, *Ajouter matériel*) + réception de texte/CSV.

### Outils Pro de Terrain (testables localement via Gérer l'offre)
- **Validateur bagage cabine & soute** : contrôle instantané sur **42+ compagnies aériennes** (Lufthansa, Ryanair, Emirates, Singapore Airlines, Delta, United, ANA, Qantas, etc.) avec suggestions d'allègement.
- **Simulateur Kit A vs Kit B** : comparez les échanges ultralégers pour mesurer exactement les grammes/oz et `%` économisés.
- **Répartition d'équipement en groupe** : attribuez tentes, réchauds et trousses de secours entre randonneurs avec équilibrage automatique.
- **CSV LighterPack & manifestes visuels** : import/export CSV RFC 4180 et génération hors ligne de grilles **PNG** et fiches **PDF**.

## Architecture Double Variante & Vie Privée

PackStride sépare strictement la confidentialité open-source de la synchronisation cloud optionnelle :

| Aspect | Variante `foss` (F-Droid, IzzyOnDroid, GitHub) | Variante `play` (Édition Google Play) |
| :--- | :--- | :--- |
| **Internet & réseau** | **100 % Hors ligne** — la permission internet est totalement absente du manifeste. | Connexion optionnelle pour la sauvegarde cloud et connexion Google facultative. |
| **Télémétrie & traceurs** | **Zéro** SDK d'analytique, de suivi ou de publicité. | **Zéro** traceur ni régie publicitaire. |
| **Cloud & compte** | Aucun (export/import JSON local uniquement). | Connexion Google/e-mail facultative avec espace Firestore isolé. |
| **Plans** | Version open-source gratuite avec aperçu Pro intégré. | Support optionnel de Google Play Billing avec aperçu Pro intégré. |

## Compiler et Vérifier depuis les Sources

Nécessite **JDK 17** et Android SDK (API 35).

```bash
./gradlew assembleFossDebug
./gradlew assembleFossRelease
./gradlew spotlessCheck detekt testFossDebugUnitTest
```

## Licence

Sous licence [Apache License 2.0](../../LICENSE).
