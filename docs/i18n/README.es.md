# PackStride (`io.appfactory.packstride`)

> **Calculadora de peso de equipo ultraligero para senderismo y viajes, validador de equipaje de mano y matriz inteligente — 100 % sin conexión, código abierto y sin anuncios.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-teal.svg)](../../LICENSE)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-brightgreen.svg)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS-Zero%20Trackers-0F766E.svg)](../../app/src/foss/)

## Aspectos destacados

PackStride sustituye las hojas de cálculo incómodas y planificadores dependientes de la nube por una app nativa Android de estilo **Guía Alpina Topográfica** construida en Kotlin, Jetpack Compose, Material 3, Room, DataStore y Jetpack Glance.

### Nivel gratuito (generoso, 100 % sin conexión, cero anuncios)
- **Almacén maestro de equipo**: biblioteca reutilizable compatible con `g`, `oz`, `lb` y `kg`, marca/notas, favoritos y clasificación **Base / Puesto / Consumible**.
- **Matriz de peso por categoría**: gráfico Canvas de barras apiladas que calcula en tiempo real **Peso Base**, **Peso de Mochila** y **Peso Total (Skin-Out)**.
- **Listas de viaje ilimitadas**: anillos de progreso, selectores de cantidad, filtros por categoría/pendientes y plantillas instantáneas (*Ruta de 1 noche*, *Fin de semana en cabina*, *Kit nómada digital*).
- **Exportaciones sin conexión**: listas compartibles en Markdown y texto plano con un toque + copia/restauración JSON completa.
- **Extras nativos de Android**: **Widget Jetpack Glance** redimensionable + **Accesos directos** (*Nuevo viaje*, *Añadir equipo*) + receptor de texto/CSV compartido.

### Herramientas Pro de campo (pruébalas localmente en Gestión de plan)
- **Validador de equipaje de mano y facturado**: comprobación instantánea en **+42 aerolíneas globales** (Lufthansa, Ryanair, Emirates, Singapore Airlines, Delta, United, ANA, Qantas, etc.) con sugerencias para aligerar peso.
- **Simulador Kit A vs. Kit B**: activa mejoras para medir exactamente los gramos/oz y `%` de peso base ahorrados.
- **Reparto de equipo en grupo**: asigna tiendas, hornillos y botiquines compartidos entre senderistas con autoequilibrado determinista.
- **CSV LighterPack y manifiestos visuales**: importación/exportación CSV RFC 4180 compatible con LighterPack y manifiestos **PNG** y **PDF** sin conexión.

## Arquitectura de doble variante y privacidad

PackStride separa estrictamente la privacidad de código abierto de la sincronización en la nube opcional:

| Aspecto | Variante `foss` (F-Droid, IzzyOnDroid, GitHub) | Variante `play` (Edición Google Play) |
| :--- | :--- | :--- |
| **Internet y red** | **100 % sin conexión** — el permiso de internet no existe en el manifiesto. | Conexión opcional para copia en la nube e inicio de sesión opcional con Google. |
| **Telemetría y rastreadores** | **Cero** bibliotecas de analítica, rastreo o publicidad. | **Cero** rastreadores ni redes publicitarias. |
| **Copia en la nube y cuenta** | Ninguna (solo exportación/importación JSON local). | Inicio de sesión opcional con Google o correo con espacio Firebase aislado. |
| **Monetización y planes** | Compilación de código abierto 100 % gratuita con selector Vista previa Pro integrado. | Soporte opcional de Google Play Billing con selector Vista previa Pro integrado. |

## Compilar y verificar desde el código fuente

Requiere **JDK 17** y Android SDK (API 35).

```bash
./gradlew assembleFossDebug
./gradlew assembleFossRelease
./gradlew spotlessCheck detekt testFossDebugUnitTest
```

## Licencia

Publicado bajo la [Licencia Apache 2.0](../../LICENSE).
