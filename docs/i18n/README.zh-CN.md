# PackStride (`io.appfactory.packstride`)

> **超轻徒步与旅行装备重量计算器、随身行李限重校验器与智能打包矩阵 — 100% 离线、开源、零广告。**

> **语言:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-teal.svg)](../../LICENSE)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-brightgreen.svg)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS-Zero%20Trackers-0F766E.svg)](../../app/src/foss/)

## 核心亮点

轻装行囊（PackStride）以**等高线高山野外指南**原生 Android 应用取代繁琐表格与依赖云端的工具，采用 Kotlin、Jetpack Compose、Material 3、Room、DataStore 与 Jetpack Glance 构建。

### 免费版（100% 离线、零广告）
- **主装备库**：支持 `g`、`oz`、`lb`、`kg` 单位换算、品牌/备注、收藏夹及 **基础 / 穿戴 / 消耗品** 分类。
- **分类重量矩阵**：交互式堆叠柱状 Canvas 图表，实时计算**基础重量**、**背包总重**与**全身负重**。
- **无限行程清单**：触感打包进度环、数量步进器、分类/待打包过滤，以及开箱即用模板（*三季过夜轻装徒步*、*周末登机轻旅行*、*数字游民数码套装*）。
- **离线导出**：一键分享 Markdown 与纯文本打包清单 + 完整 JSON 备份与恢复。
- **Android 原生能力**：可调整大小的 **Jetpack Glance 桌面小组件** + **应用快捷方式** + 分享接收文本/CSV。

### Pro 进阶野外工具（可在方案管理中本地预览测试）
- **航司随身与托运校验器**：即时检查 **42+ 家全球航司**（汉莎、瑞安、阿联酋、新航、达美、美联航、全日空、澳航等）限重并提供减重建议。
- **方案 A vs 方案 B 减重模拟器**：切换轻量化升级，精确测算节省的克数/盎司与百分比。
- **多人团队装备分摊**：将公用帐篷、炉具、急救包分配给队员并运行确定性自动负重平衡。
- **LighterPack CSV 与可视化清单**：RFC 4180 LighterPack CSV 双向导入导出，以及离线 **PNG** 网格和 **PDF** 行程单生成。

## 双变体架构与隐私保护

PackStride 采用严格的双变体架构，将开源离线隐私与可选云同步彻底隔离：

| 维度 | `foss` 变体 (F-Droid, IzzyOnDroid, GitHub) | `play` 变体 (Google Play 版) |
| :--- | :--- | :--- |
| **网络权限** | **100% 离线** — 清单文件中完全不包含网络权限。 | 仅在用户主动云同步或登录时使用网络。 |
| **遥测与追踪** | **零**分析、追踪或广告 SDK。 | **零**追踪器或广告网络。 |
| **云备份与账号** | 无（仅本地 JSON 导出与导入）。 | 可选 Google / 邮箱登录，独立隔离的 Firestore 数据空间。 |
| **订阅与方案** | 完全免费开源构建，内置 Pro 预览切换开关。 | 可选 Google Play 计费支持，内置 Pro 预览切换开关。 |

## 从源码构建与验证

需要 **JDK 17** 和 Android SDK (API 35)。

```bash
./gradlew assembleFossDebug
./gradlew assembleFossRelease
./gradlew spotlessCheck detekt testFossDebugUnitTest
```

## 开源协议

基于 [Apache License 2.0](../../LICENSE) 开源。
