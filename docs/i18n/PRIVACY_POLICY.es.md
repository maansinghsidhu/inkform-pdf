# InkForm — Política de Privacidad

**Última actualización:** 2026-12-02 · **ID de paquete:** `io.appfactory.inkform`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Procesamiento de Documentos en el Dispositivo Primero
El llenado de PDF, la captura de firmas manuscritas, la limpieza en perspectiva de formularios en papel, el análisis AcroForm y la detección OCR de campos en el dispositivo (Tesseract 5 en `foss`, Google ML Kit en `play`) se ejecutan **100 % en tu dispositivo**. Tus PDF, escaneos, firmas y perfiles de identidad nunca salen de tu teléfono salvo que inicies explícitamente una exportación de respaldo o sincronización opcional en la nube.

## 2. Cero Anuncios y Cero Rastreadores
InkForm no contiene **ningún SDK publicitario**, **ninguna analítica de comportamiento** ni **ninguna biblioteca de rastreo de terceros**. Los PDF exportados nunca incluyen marcas de agua promocionales ni límites de páginas.

## 3. Modo Sin Conexión de Código Abierto (Variante `foss`)
La compilación de código abierto `foss` (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) declara **cero permiso `INTERNET`**. Los perfiles de identidad se cifran en reposo con AES-256-GCM respaldado por Android Keystore, y las copias JSON portátiles se escriben únicamente en el almacenamiento local (`context.filesDir/backups`).

## 4. Sincronización Opcional en la Nube (Variante `play`)
El inicio de sesión es estrictamente opcional. Si eliges iniciar sesión con Google (Credential Manager) o correo/contraseña en la compilación de Google Play, la autenticación usa el inquilino aislado `inkform-pdf-jpsxt` de Firebase Auth y los respaldos cifrados se sincronizan únicamente con la base de datos Cloud Firestore aislada `inkform-pdf`. Puedes cerrar sesión en un toque o eliminar permanentemente tu cuenta en la nube y tus datos en cualquier momento desde **Ajustes**.

## 5. Control de Almacenamiento Local y Portabilidad de Datos
Conservas control total sobre tus documentos y bóveda de identidad en todo momento:
- Exporta copias portátiles en JSON de perfiles y espacio de trabajo directamente desde **Ajustes**.
- Limpia cachés temporales de escaneo y renderizado en un toque.
- Protege firmas y sellos oficiales guardados mediante biometría de Android.
- Elimina permanentemente tu cuenta local o en la nube directamente dentro de la app.

## 6. Aviso Legal y de Verificación Documental
InkForm te ayuda a llenar, firmar, aplanar y adjuntar resúmenes de auditoría SHA-256 a formularios PDF y en papel. Salvo acuerdo expreso de la parte receptora conforme a las leyes aplicables de firma electrónica, una firma electrónica o suma SHA-256 generada localmente no constituye certificación notarial ni PKI criptográfica oficial. Revisa siempre los PDF aplanados antes de enviarlos.
