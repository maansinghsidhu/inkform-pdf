# InkForm — Política de Privacidade

**Última atualização:** 2026-12-02 · **ID do pacote:** `io.appfactory.inkform`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Processamento de Documentos no Dispositivo Primeiro
O preenchimento de PDFs, a captura de assinaturas manuscritas, a limpeza em perspectiva de formulários em papel, a leitura de AcroForm e a detecção de campos por OCR no dispositivo (Tesseract 5 em `foss`, Google ML Kit em `play`) são executados **100% no seu dispositivo**. Seus PDFs, digitalizações, assinaturas e perfis de identidade nunca saem do aparelho, a menos que você inicie explicitamente uma exportação de backup ou sincronização opcional na nuvem.

## 2. Zero Anúncios e Zero Rastreadores
O InkForm não contém **SDKs de publicidade**, **análise comportamental** nem **bibliotecas de rastreamento de terceiros**. PDFs exportados nunca recebem marcas d'água promocionais ou limites de páginas.

## 3. Modo Offline de Código Aberto (Variante `foss`)
A compilação de código aberto `foss` (distribuída no F-Droid, IzzyOnDroid e GitHub Releases) declara **zero permissão `INTERNET`**. Perfis de identidade são criptografados em repouso com AES-256-GCM no Android Keystore, e backups JSON portáteis são gravados apenas localmente (`context.filesDir/backups`).

## 4. Sincronização Opcional na Nuvem (Variante `play`)
O login é estritamente opcional. Se você optar por entrar com Google (Credential Manager) ou E-mail/Senha na versão da Google Play, a autenticação usa o inquilino isolado `inkform-pdf-jpsxt` do Firebase Auth e os backups criptografados são sincronizados apenas com o banco Cloud Firestore `inkform-pdf`. Você pode sair em um toque ou excluir permanentemente sua conta e dados da nuvem a qualquer momento em **Configurações**.

## 5. Controle de Armazenamento Local e Portabilidade de Dados
Você mantém controle total dos seus documentos e cofre de identidade:
- Exporte snapshots JSON portáteis dos perfis e documentos direto de **Configurações**.
- Limpe caches temporários de captura e renderização em um toque.
- Proteja assinaturas e carimbos oficiais com a biometria do Android.
- Exclua permanentemente sua conta local ou na nuvem dentro do próprio aplicativo.

## 6. Aviso Legal e de Verificação Documental
O InkForm ajuda você a preencher, assinar, achatar e anexar resumos de auditoria SHA-256 em formulários PDF e em papel. Salvo acordo expresso entre as partes nos termos da legislação de assinatura eletrônica aplicável, uma assinatura eletrônica ou soma SHA-256 gerada localmente não substitui reconhecimento de firma nem certificado PKI governamental. Sempre revise os PDFs achatados antes de enviá-los.
