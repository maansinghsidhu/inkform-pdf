# InkForm — Llena y Firma Formularios PDF y en Papel Sin Conexión

**Llena, firma y autodetecta formularios PDF o en papel 100 % sin conexión — cero marcas de agua, cero anuncios y cero cuentas obligatorias.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-1D3557?style=flat-square)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-2B5B4E?style=flat-square)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-B5832A?style=flat-square)](../../app/src/foss)

> Diseñado con una estética serena de **Mesa de Dibujo y Tinta de Pluma** en Material 3 (*Folio Pergamino Cálido* en modo claro y *Pizarra de Dibujo y Lámpara de Latón* en modo oscuro), InkForm abre directo en tus documentos sin muro de inicio de sesión. Ver [docs/DESIGN_IDENTITY.md](../DESIGN_IDENTITY.md).

---

## Resumen Gratis vs. Pro

InkForm incluye un `EntitlementRepository` unificado (`BuildConfig.BILLING_ENABLED = false`) con una vista comparativa de **Planes de InkForm** y un selector desplegable de **Opciones de Desarrollador y Vista Previa** en Ajustes para probar ambos niveles sin conexión.

| Capacidad | Nivel Gratis | Nivel Pro |
| :--- | :--- | :--- |
| **Estudio Toca y Llena para PDF y Formularios** | Texto, casillas (`✓`), cruces (`✕`), fechas, iniciales | Todo lo de Gratis |
| **Panel de Firma con Pluma Estilográfica** | Trazos Bézier sensibles a la velocidad, 3 tinteros, control de plumilla | Todo lo de Gratis + Bloqueo biométrico |
| **Escáner de Formularios en Papel** | Captura CameraX + Limpieza Pergamino / B/N Alto Contraste / Original | Todo lo de Gratis |
| **Perfiles de Identidad (AES-256-GCM)** | 1 perfil local cifrado | Perfiles ilimitados Personales, Empresa y Familia |
| **Visión IA Local de Campos** | Banco interactivo de prueba (3 plantillas) | Detección en vivo de líneas, casillas y AcroForm + autollenado en 1 toque |
| **Sellos, Lotes y Auditoría** | Exportación PDF limpia sin marcas de agua | Sellos oficiales de empresa, paquetes por lotes y sellos de auditoría SHA-256 |

---

## Garantía de Privacidad

| Garantía | Compilación FOSS (`foss`) | Compilación Play (`play`) |
| :--- | :--- | :--- |
| **Llenado, Firma y Escaneo Base** | 100 % en el dispositivo / Sin conexión | 100 % en el dispositivo / Sin conexión |
| **Anuncios y Rastreadores** | Ninguno (Cero) | Ninguno (Cero) |
| **Marcas de agua o límite de páginas** | Ninguno (Cero) | Ninguno (Cero) |
| **Permiso `INTERNET`** | No solicitado | Solo para sincronización o diagnóstico opcional |
| **Google Play Services / Firebase** | Excluido por completo al compilar | Aislado estrictamente en `src/play/` (opcional) |
| **Control y Eliminación de Cuenta** | No necesario (100 % local) | Google + Correo opcional; cerrar sesión en 1 toque y eliminación permanente en 2 pasos |
| **Cifrado de Perfiles en Reposo** | AES-256-GCM (`AndroidKeyStore`) | AES-256-GCM (`AndroidKeyStore`) |

---

## Arquitectura Dual (`foss` vs `play`)

Todos los modelos de dominio, persistencia Room, `ProfileCryptoEngine` AES-256-GCM, `AcroFormParser`, `FormGeometryDetector`, `PaperFormImageProcessor`, `BezierSignatureSmoother`, `AuditDigest` y la UI Compose viven en `app/src/main/`:

- **`FormOcrEngine`**:
  - `foss`: Tesseract 5 de código abierto Apache-2.0 (`tesseract4android`) + detección geométrica en Kotlin puro.
  - `play`: Google ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`).
- **`AccountAuthRepository` y `CloudBackupRepository`**:
  - `foss`: Bóveda local sin conexión y exportación JSON portátil (`context.filesDir/backups`) sin llamadas de red.
  - `play`: Credential Manager (Google Sign-In) + Firebase Auth opcional (inquilino `inkform-pdf-jpsxt`) + respaldo cifrado en Firestore (`inkform-pdf`), Remote Config, Crashlytics y eliminación en dos pasos.
- **Superficies Nativas Android**:
  - Visor PDF predeterminado y destino de compartir (`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE`).
  - Atajos de App (`Capturar y Firmar`, `Firmar Último PDF`, `Perfiles`).
  - Widget Glance en pantalla de inicio (`InkFormGlanceWidget`).

---

## Compilar desde el Código Fuente

Requiere JDK 17 y Android SDK 35 (`compileSdk = 35`, `minSdk = 26`):

```bash
./gradlew assembleFossDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest
```

---

## Privacidad, Soporte y Licencia

- **Repositorio y Soporte**: [https://github.com/maansinghsidhu/inkform-pdf](https://github.com/maansinghsidhu/inkform-pdf)
- **Política de Privacidad**: Ver [PRIVACY_POLICY.es.md](PRIVACY_POLICY.es.md).
- **Código Fuente**: Licencia [Apache License 2.0](../../LICENSE).
