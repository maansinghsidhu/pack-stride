# PackStride (`io.appfactory.packstride`)

> **초경량 백패킹·여행 장비 무게 계산기, 기내 수하물 검증기 및 스마트 패킹 매트릭스 — 100% 오프라인, 오픈소스, 광고 없음.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-teal.svg)](../../LICENSE)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-brightgreen.svg)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS-Zero%20Trackers-0F766E.svg)](../../app/src/foss/)

## 주요 기능

PackStride(팩스트라이드)는 불편한 스프레드시트와 클라우드 의존 앱을 대체하는 **지형도 알파인 필드 가이드** 스타일의 네이티브 Android 앱입니다 (Kotlin, Jetpack Compose, Material 3, Room, DataStore, Jetpack Glance).

### 무료 등급 (100% 오프라인, 광고 제로)
- **마스터 장비 보관함**: `g`, `oz`, `lb`, `kg` 단위 변환, 브랜드/메모, 즐겨찾기 및 **베이스 / 착용 / 소모품** 분류를 지원하는 재사용 장비 라이브러리.
- **카테고리별 무게 매트릭스**: **베이스 무게**, **배낭 합계**, **총 무게**를 실시간으로 계산하는 누적 막대 Canvas 차트.
- **무제한 여행 체크리스트**: 진행률 링, 수량 조절 버튼, 필터 및 시작 템플릿(*3계절 1박 하이킹*, *주말 기내 수하물*, *디지털 노마드 테크 키트*).
- **오프라인 내보내기**: 원탭 Markdown·일반 텍스트 공유 및 전체 JSON 백업/복원.
- **네이티브 Android 기능**: 크기 조절 가능한 **Jetpack Glance 위젯** + **앱 바로가기** + CSV 텍스트 공유 수신.

### Pro 필드 도구 (요금제 관리에서 로컬 테스트 가능)
- **항공사 수하물 검증기**: **전 세계 42개 이상 항공사**(루프트한자, 라이언에어, 에미레이트, 싱가포르항공, 델타, 유나이티드, ANA, 콴타스 등) 제한 즉시 판별 및 감량 제안.
- **키트 A vs B 경량화 시뮬레이터**: 가벼운 장비 교체를 토글하여 절감 그램/온스와 `%`를 정확히 계산.
- **다인 그룹 장비 분배**: 공용 텐트, 스토브, 구급 키트를 팀원에게 배정하고 자동으로 무게 균형 조정.
- **LighterPack CSV 및 시각적 매니페스트**: RFC 4180 LighterPack CSV 양방향 지원 및 오프라인 **PNG** / **PDF** 매니페스트 생성.

## 듀얼 플레이버 아키텍처 및 개인정보 보호

PackStride는 오픈소스 프라이버시와 선택적 클라우드 동기화를 엄격히 분리합니다:

| 구분 | `foss` 플레이버 (F-Droid, IzzyOnDroid, GitHub) | `play` 플레이버 (Google Play 에디션) |
| :--- | :--- | :--- |
| **인터넷 및 네트워크** | **100% 오프라인** — 매니페스트에 인터넷 권한이 전혀 없습니다. | 사용자가 요청한 클라우드 동기화 및 선택적 로그인 시에만 연결. |
| **원격 분석 및 추적기** | 분석, 추적 또는 광고 라이브러리 **제로**. | 추적기 또는 광고 네트워크 **제로**. |
| **클라우드 백업 및 계정** | 없음 (로컬 JSON 내보내기/가져오기만 지원). | 격리된 Firestore 워크스페이스를 사용하는 선택적 Google/이메일 로그인. |
| **요금제** | Pro 미리보기 전환이 포함된 100% 무료 오픈소스 빌드. | Pro 미리보기 전환이 포함된 선택적 Google Play 결제 지원. |

## 소스에서 빌드 및 검증

**JDK 17** 및 Android SDK (API 35)가 필요합니다.

```bash
./gradlew assembleFossDebug
./gradlew assembleFossRelease
./gradlew spotlessCheck detekt testFossDebugUnitTest
```

## 라이선스

[Apache License 2.0](../../LICENSE)에 따라 라이선스가 부여됩니다.
