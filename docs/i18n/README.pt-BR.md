# InkForm — Preencha e Assine PDFs e Formulários em Papel Offline

**Preencha, assine e detecte campos de PDFs ou formulários em papel 100% offline — sem marcas d'água, sem anúncios e sem conta obrigatória.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-1D3557?style=flat-square)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-2B5B4E?style=flat-square)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-B5832A?style=flat-square)](../../app/src/foss)

> Projetado com uma identidade calma de **Mesa de Desenho e Tinta de Caneta-Tinteiro** em Material 3 (*Fólio Pergaminho Quente* no modo claro, *Ardósia de Desenho e Luminária de Latão* no modo escuro), o InkForm abre direto nos seus documentos sem tela de login obrigatória. Veja [docs/DESIGN_IDENTITY.md](../DESIGN_IDENTITY.md).

---

## Resumo Grátis vs. Pro

O InkForm traz um `EntitlementRepository` unificado (`BuildConfig.BILLING_ENABLED = false`) com comparativo de **Planos InkForm** e um seletor em **Opções de Desenvolvedor e Prévia** nas Configurações para testar ambos os planos offline.

| Recurso | Plano Grátis | Plano Pro |
| :--- | :--- | :--- |
| **Estúdio Tocar e Preencher PDF** | Texto, vistos (`✓`), cruzes (`✕`), datas, iniciais | Tudo do Grátis |
| **Painel de Assinatura Caneta-Tinteiro** | Traços Bézier sensíveis à velocidade, 3 tinteiros, controle de pena | Tudo do Grátis + Bloqueio biométrico |
| **Scanner de Formulários em Papel** | Captura CameraX + Limpeza Pergaminho / P&B Alto Contraste / Original | Tudo do Grátis |
| **Perfis de Identidade (AES-256-GCM)** | 1 perfil local criptografado | Perfis ilimitados Pessoais, Empresa e Família |
| **Visão IA Local de Campos** | Bancada interativa de demonstração (3 modelos) | Detecção ao vivo de linhas, caixas e AcroForm + autopreenchimento em 1 toque |
| **Carimbos, Lotes e Auditoria** | Exportação de PDF limpa sem marca d'água | Carimbos oficiais, pacotes em lote e selos SHA-256 |

---

## Garantia de Privacidade

| Garantia | Compilação FOSS (`foss`) | Compilação Play (`play`) |
| :--- | :--- | :--- |
| **Preencher, Assinar e Escanear** | 100% no dispositivo / Offline | 100% no dispositivo / Offline |
| **Anúncios e Rastreadores** | Nenhum (Zero) | Nenhum (Zero) |
| **Marcas d'água ou limite de páginas** | Nenhum (Zero) | Nenhum (Zero) |
| **Permissão `INTERNET`** | Não solicitada | Apenas para sincronização ou diagnóstico opcional |
| **Google Play Services / Firebase** | Totalmente excluído na compilação | Isolado em `src/play/` (opcional) |
| **Controle e Exclusão de Conta** | Desnecessário (100% local) | Google + E-mail opcionais; sair em 1 toque e exclusão definitiva em 2 etapas |
| **Criptografia de Perfis** | AES-256-GCM (`AndroidKeyStore`) | AES-256-GCM (`AndroidKeyStore`) |

---

## Arquitetura Dual (`foss` vs `play`)

Modelos de domínio, banco Room, `ProfileCryptoEngine` AES-256-GCM, `AcroFormParser`, `FormGeometryDetector`, `PaperFormImageProcessor`, `BezierSignatureSmoother`, `AuditDigest` e a interface Compose ficam em `app/src/main/`:

- **`FormOcrEngine`**:
  - `foss`: Tesseract 5 de código aberto Apache-2.0 (`tesseract4android`) + detecção geométrica em Kotlin puro.
  - `play`: Google ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`).
- **`AccountAuthRepository` e `CloudBackupRepository`**:
  - `foss`: Cofre local offline e exportação JSON portátil (`context.filesDir/backups`) sem chamadas de rede.
  - `play`: Credential Manager (Login Google) + Firebase Auth opcional (inquilino `inkform-pdf-jpsxt`) + backup criptografado no Firestore (`inkform-pdf`), Remote Config e Crashlytics.
- **Recursos Nativos Android**:
  - Leitor de PDF padrão e destino de compartilhamento (`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE`).
  - Atalhos do app (`Capturar e Assinar`, `Assinar Último PDF`, `Perfis`).
  - Widget Glance na tela inicial (`InkFormGlanceWidget`).

---

## Compilar a partir do Código-Fonte

Requer JDK 17 e Android SDK 35 (`compileSdk = 35`, `minSdk = 26`):

```bash
./gradlew assembleFossDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest
```

---

## Privacidade, Suporte e Licença

- **Repositório e Suporte**: [https://github.com/maansinghsidhu/inkform-pdf](https://github.com/maansinghsidhu/inkform-pdf)
- **Política de Privacidade**: Veja [PRIVACY_POLICY.pt-BR.md](PRIVACY_POLICY.pt-BR.md).
- **Código-Fonte**: Licenciado sob a [Apache License 2.0](../../LICENSE).
