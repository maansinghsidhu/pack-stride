# PackStride (`io.appfactory.packstride`)

> **UL登山・旅行向け装備重量計算、機内持込手荷物チェッカー、スマートパッキングマトリクス — 100%オフライン、オープンソース、広告ゼロ。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-teal.svg)](../../LICENSE)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-brightgreen.svg)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS-Zero%20Trackers-0F766E.svg)](../../app/src/foss/)

## 主な特徴

PackStride（パックストライド）は、煩雑なスプレッドシートやクラウド依存ツールに代わる、**地形図アルパイン・フィールドガイド**スタイルのネイティブAndroidアプリです（Kotlin, Jetpack Compose, Material 3, Room, DataStore, Jetpack Glance製）。

### 無料プラン（100%オフライン・広告なし）
- **マスターギアロッカー**: `g` / `oz` / `lb` / `kg` 変換、ブランド・メモ、お気に入り、**ベース / 着用 / 消耗品** 分類に対応した再利用可能な装備ライブラリ。
- **カテゴリ別重量マトリクス**: **ベース重量**・**パック合計**・**総重量**をリアルタイム計算する積み上げ棒グラフ。
- **無制限のパッキングリスト**: 進捗リング、数量ステッパー、フィルター、即用テンプレート（*3シーズン1泊ハイク*、*週末機内持込*、*デジタルノマド装備*）。
- **オフライン出力**: ワンタップのMarkdown／プレーンテキスト共有＆完全なJSONバックアップ／復元。
- **Androidネイティブ機能**: リサイズ可能な **Jetpack Glanceウィジェット** ＋ **アプリアイコンショートカット** ＋ 共有CSV受信。

### Pro フィールドツール（プラン管理からローカル試用可能）
- **航空会社 手荷物制限チェッカー**: **世界42社以上**（ルフトハンザ、ライアンエアー、エミレーツ、シンガポール航空、デルタ、ユナイテッド、ANA、カンタス等）の制限を即時判定し削減候補を提示。
- **キットA vs キットB 軽量化シミュレーター**: 軽量装備への交換をトグルし、削減グラム・オンスと削減率(%)を正確に算出。
- **グループ共同装備の自動配分**: テント・ストーブ・救急セットをメンバーに割り当て、負荷を均等に自動バランス。
- **LighterPack CSV＆ビジュアル出力**: RFC 4180 準拠のLighterPack CSV双方向入出力と、オフラインの **PNG** / **PDF** マニフェスト生成。

## デュアルフレーバー設計とプライバシー

PackStrideはオープンソースのプライバシーと任意のクラウド同期を厳格に分離しています。

| 項目 | `foss` フレーバー (F-Droid, IzzyOnDroid, GitHub) | `play` フレーバー (Google Play版) |
| :--- | :--- | :--- |
| **通信とネットワーク** | **100% オフライン** — マニフェストにインターネット権限がありません。 | ユーザー操作による任意のクラウド同期・サインイン時のみ通信。 |
| **計測・トラッカー** | 解析・追跡・広告ライブラリ **ゼロ**。 | トラッカー・広告ネットワーク **ゼロ**。 |
| **クラウド保存とアカウント** | なし（ローカルJSON出力・復元のみ）。 | 任意のGoogle/メールログインと隔離されたFirestore領域。 |
| **プラン** | Proプレビュー切替を備えた完全無料オープンソースビルド。 | Proプレビュー切替を備えた任意のGoogle Play Billing対応。 |

## ソースからのビルドと検証

**JDK 17** および Android SDK (API 35) が必要です。

```bash
./gradlew assembleFossDebug
./gradlew assembleFossRelease
./gradlew spotlessCheck detekt testFossDebugUnitTest
```

## ライセンス

[Apache License 2.0](../../LICENSE) の下で公開されています。
