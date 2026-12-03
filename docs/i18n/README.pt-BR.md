# PackStride (`io.appfactory.packstride`)

> **Calculadora de peso de equipamentos ultraleves para trilhas e viagens, validador de bagagem de mão e matriz inteligente — 100% offline, código aberto e sem anúncios.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-teal.svg)](../../LICENSE)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-brightgreen.svg)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS-Zero%20Trackers-0F766E.svg)](../../app/src/foss/)

## Destaques

O PackStride substitui planilhas complicadas e planejadores dependentes de nuvem por um app nativo Android com visual **Guia Alpino Topográfico**, construído em Kotlin, Jetpack Compose, Material 3, Room, DataStore e Jetpack Glance.

### Plano Gratuito (100% Offline, Zero Anúncios)
- **Depósito principal de equipamentos**: biblioteca reutilizável com conversão em `g`, `oz`, `lb` e `kg`, marca/notas, favoritos e classificação **Base / Vestido / Consumível**.
- **Matriz de peso por categoria**: gráfico Canvas de barras empilhadas que calcula em tempo real **Peso Base**, **Total da Mochila** e **Peso Total**.
- **Checklists ilimitados**: anel de progresso tátil, seletores de quantidade, filtros e modelos iniciais (*Trilha de 1 noite*, *Fim de semana na cabine*, *Kit nômade digital*).
- **Exportações offline**: listas em Markdown e texto simples com um toque + backup/restauração completa em JSON.
- **Recursos nativos Android**: **Widget Jetpack Glance** redimensionável + **Atalhos do app** (*Nova viagem*, *Adicionar item*) + receptor de texto/CSV compartilhado.

### Ferramentas Pro de Campo (teste localmente em Gerenciar Plano)
- **Validador de bagagem aérea**: verificação instantânea em **42+ companhias aéreas globais** (Lufthansa, Ryanair, Emirates, Singapore Airlines, Delta, United, ANA, Qantas, etc.) com sugestões de redução.
- **Simulador Kit A vs. Kit B**: ative trocas mais leves para medir gramas/oz e `%` de economia.
- **Divisão de equipamento em grupo**: atribua barracas, fogareiros e kits médicos entre trilheiros com autoequilíbrio determinístico.
- **CSV LighterPack e manifestos visuais**: importação/exportação CSV RFC 4180 e geração offline de manifestos **PNG** e **PDF**.

## Arquitetura Dual-Flavor e Privacidade

O PackStride separa estritamente a privacidade open-source da sincronização opcional na nuvem:

| Aspecto | Variante `foss` (F-Droid, IzzyOnDroid, GitHub) | Variante `play` (Edição Google Play) |
| :--- | :--- | :--- |
| **Internet e rede** | **100% Offline** — permissão de internet ausente do manifesto. | Conexão opcional apenas para sincronização na nuvem e login opcional. |
| **Telemetria e rastreadores** | **Zero** bibliotecas de analytics, rastreamento ou anúncios. | **Zero** rastreadores ou redes de anúncios. |
| **Backup na nuvem e conta** | Nenhum (apenas exportação/importação JSON local). | Login opcional com Google ou e-mail com workspace Firebase isolado. |
| **Planos e monetização** | Compilação open-source gratuita com seletor de prévia Pro integrado. | Suporte opcional ao Google Play Billing com seletor de prévia Pro integrado. |

## Compilar e Verificar do Código-Fonte

Requer **JDK 17** e Android SDK (API 35).

```bash
./gradlew assembleFossDebug
./gradlew assembleFossRelease
./gradlew spotlessCheck detekt testFossDebugUnitTest
```

## Licença

Licenciado sob a [Licença Apache 2.0](../../LICENSE).
