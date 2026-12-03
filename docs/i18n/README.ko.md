# InkForm — 오프라인 PDF 및 종이 서식 작성·서명 스튜디오

**PDF와 종이 문서를 100% 오프라인으로 작성, 서명하고 입력란을 자동 인식하세요 — 워터마크 없음, 광고 없음, 필수 로그인 없음.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-1D3557?style=flat-square)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-2B5B4E?style=flat-square)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-B5832A?style=flat-square)](../../app/src/foss)

> 차분한 **제도판과 만년필 잉크** Material 3 디자인(라이트 모드는 *따뜻한 벨럼 폴리오*, 다크 모드는 *제도 슬레이트 & 황동 램프*)으로 제작되어 로그인 장벽 없이 바로 문서를 열 수 있습니다. [docs/DESIGN_IDENTITY.md](../DESIGN_IDENTITY.md)를 참고하세요.

---

## 무료 vs. Pro 요약

InkForm은 통합 `EntitlementRepository`(`BuildConfig.BILLING_ENABLED = false`)를 탑재하여 **InkForm 요금제** 비교 화면과 설정의 **개발자 및 미리보기 옵션** 스위치를 통해 두 등급을 오프라인에서 모두 테스트할 수 있습니다.

| 기능 | 무료 등급 | Pro 등급 |
| :--- | :--- | :--- |
| **탭 작성 PDF 및 양식 스튜디오** | 텍스트, 체크(`✓`), 가위표(`✕`), 날짜, 이니셜 | 무료의 모든 기능 |
| **만년필 서명 패드** | 속도 반응 베지어 곡선, 잉크병 3종, 펜촉 굵기 슬라이더 | 무료 전체 + 생체 인식 잠금 |
| **종이 서식 스캐너** | CameraX 촬영 + 벨럼 보정 / 고대비 흑백 / 원본 | 무료의 모든 기능 |
| **신원 프로필 (AES-256-GCM)** | 암호화된 로컬 프로필 1개 | 개인, 비즈니스, 가족 프로필 무제한 |
| **온디바이스 AI 필드 비전** | 인터랙티브 데모 벤치 (템플릿 3종) | 밑줄·칸·체크박스·AcroForm 실시간 감지 + 원탭 자동 채우기 |
| **도장, 일괄 처리 및 감사** | 워터마크 없는 깔끔한 PDF 내보내기 | 공식 회사 도장, 일괄 문서 묶음 & SHA-256 감사 인장 |

---

## 개인정보 보호 보장

| 보장 항목 | FOSS 빌드 (`foss`) | Play 빌드 (`play`) |
| :--- | :--- | :--- |
| **기본 작성, 서명 및 스캔** | 100% 기기 내 / 오프라인 | 100% 기기 내 / 오프라인 |
| **광고 및 추적기** | 없음 (Zero) | 없음 (Zero) |
| **워터마크 또는 페이지 제한** | 없음 (Zero) | 없음 (Zero) |
| **`INTERNET` 권한** | 요청하지 않음 | 선택적 동기화/진단 시에만 사용 |
| **Google Play Services / Firebase** | 컴파일 시 완전히 제외 | `src/play/`에 엄격히 격리 (선택 사항) |
| **계정 제어 및 삭제** | 불필요 (100% 로컬) | 선택적 Google/이메일 로그인; 원탭 로그아웃 및 2단계 영구 삭제 |
| **저장 시 프로필 암호화** | AES-256-GCM (`AndroidKeyStore`) | AES-256-GCM (`AndroidKeyStore`) |

---

## 듀얼 플레이버 아키텍처 (`foss` vs `play`)

핵심 도메인 모델, Room DB, AES-256-GCM `ProfileCryptoEngine`, `AcroFormParser`, `FormGeometryDetector`, `PaperFormImageProcessor`, `BezierSignatureSmoother`, `AuditDigest` 및 Compose UI는 `app/src/main/`에 위치합니다:

- **`FormOcrEngine`**:
  - `foss`: Apache-2.0 오픈소스 Tesseract 5 (`tesseract4android`) + 순수 Kotlin 기하학 탐지.
  - `play`: Google ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`).
- **`AccountAuthRepository` & `CloudBackupRepository`**:
  - `foss`: 네트워크 호출 없는 오프라인 로컬 보관함 및 휴대용 JSON 내보내기(`context.filesDir/backups`).
  - `play`: Credential Manager (Google 로그인) + 선택적 Firebase Auth(`inkform-pdf-jpsxt` 테넌트) + Firestore(`inkform-pdf`) 암호화 백업.
- **네이티브 Android 연동**:
  - 기본 PDF 뷰어 및 공유 대상(`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE`).
  - 앱 바로가기(`스캔 및 서명`, `최근 PDF 서명`, `프로필`).
  - Glance 홈 화면 위젯(`InkFormGlanceWidget`).

---

## 소스에서 빌드하기

JDK 17 및 Android SDK 35 (`compileSdk = 35`, `minSdk = 26`)가 필요합니다:

```bash
./gradlew assembleFossDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest
```

---

## 개인정보 보호, 지원 및 라이선스

- **저장소 및 지원**: [https://github.com/maansinghsidhu/inkform-pdf](https://github.com/maansinghsidhu/inkform-pdf)
- **개인정보 처리방침**: [PRIVACY_POLICY.ko.md](PRIVACY_POLICY.ko.md)를 확인하세요.
- **소스 코드 라이선스**: [Apache License 2.0](../../LICENSE)
