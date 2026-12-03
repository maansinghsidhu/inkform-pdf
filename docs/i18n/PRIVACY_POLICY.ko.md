# InkForm — 개인정보 처리방침

**최종 업데이트:** 2026-12-02 · **패키지 ID:** `io.appfactory.inkform`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 온디바이스 문서 처리 우선
PDF 입력, 손글씨 서명 캡처, 종이 양식 원근 보정, AcroForm 파싱 및 온디바이스 OCR 필드 감지(`foss`에서는 Tesseract 5, `play`에서는 Google ML Kit)는 **100% 사용자의 기기 내에서 실행**됩니다. 사용자가 명시적으로 백업 내보내기나 선택적 클라우드 동기화를 실행하지 않는 한 PDF, 스캔본, 서명, 신원 프로필은 기기를 벗어나지 않습니다.

## 2. 광고 및 추적기 제로
InkForm에는 **광고 SDK**, **행동 분석**, **서드파티 추적 라이브러리**가 전혀 포함되어 있지 않습니다. 내보낸 PDF에는 홍보용 워터마크나 페이지 제한이 적용되지 않습니다.

## 3. 오픈소스 오프라인 모드 (`foss` 버전)
F-Droid, IzzyOnDroid 및 GitHub Releases를 통해 배포되는 오픈소스 `foss` 빌드는 **`INTERNET` 권한을 전혀 요청하지 않습니다**. 신원 프로필은 Android Keystore 기반 AES-256-GCM으로 암호화되어 저장되며 휴대용 JSON 백업도 로컬 저장소(`context.filesDir/backups`)에만 기록됩니다.

## 4. 선택적 클라우드 동기화 (`play` 버전)
계정 로그인은 전적으로 선택 사항입니다. Google Play 빌드에서 Google(Credential Manager) 또는 이메일/비밀번호로 로그인하는 경우, 인증은 격리된 Firebase Auth 테넌트 `inkform-pdf-jpsxt`를 통해 처리되며 암호화된 백업은 격리된 Cloud Firestore 데이터베이스 `inkform-pdf`에만 동기화됩니다. **설정**에서 언제든지 한 번의 탭으로 로그아웃하거나 2단계 재인증을 거쳐 클라우드 계정과 동기화 데이터를 영구 삭제할 수 있습니다.

## 5. 로컬 저장소 제어 및 데이터 이동성
문서와 신원 보관함에 대한 모든 제어권은 항상 사용자에게 있습니다:
- **설정**에서 프로필 및 작업 공간의 휴대용 JSON 스냅샷을 직접 내보낼 수 있습니다.
- 한 번의 탭으로 임시 스캔 및 렌더링 캐시를 비울 수 있습니다.
- 저장된 서명과 공식 도장을 Android 생체 인증으로 잠글 수 있습니다.
- 앱 내에서 로컬 또는 클라우드 계정을 영구 삭제할 수 있습니다.

## 6. 법률 및 문서 검증 안내
InkForm은 PDF 및 종이 서식의 작성, 서명, 병합(플래튼) 및 SHA-256 감사 다이제스트 첨부를 지원합니다. 관련 전자서명법에 따라 수신 측과 별도로 합의한 경우를 제외하고, 로컬에서 생성된 전자서명이나 SHA-256 체크섬은 공증이나 정부 공인 PKI 인증을 대체하지 않습니다. 제출 전 병합된 PDF를 반드시 확인하세요.
