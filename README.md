# 7iTAX - 1인 개발자 절세 SaaS

1인 개발자(사업자)를 위한 거래 기반 절세 특화 서비스입니다.
결제부터 장부 작성, 세목 분류, 세금 계산, 절세 전략까지 하나의 앱에서 처리합니다.

## 핵심 파이프라인

```
거래 발생 → 데이터 확보 → 자동 분류 → 기장 → 세금 계산 → 절세 전략
```

## 프로젝트 구조

```
S14P21C203/
├── BE/         Spring Boot 3.x (Java 17) — REST API 서버
├── FE/         Android (Kotlin, Jetpack Compose) — 모바일 앱
├── ai/         FastAPI (Python 3.11) — AI 챗봇 / 세목 분류
├── db/         PostgreSQL 초기화 및 마이그레이션 SQL
├── exec/       포팅 매뉴얼 및 산출물
└── docs/       API 문서
```

## 기술 스택

| 구분 | 기술 |
|------|------|
| Backend | Java 17, Spring Boot 3.x, Spring Security, JPA, Redis |
| Frontend | Kotlin, Jetpack Compose, Hilt, Retrofit, CameraX |
| AI | Python 3.11, FastAPI, LangChain, ChromaDB, OpenAI API |
| Database | PostgreSQL 16, Redis 7 |
| Infra | Docker, Jenkins, Nginx |
| 외부 API | SSAFY 금융망, GMS (OpenAI 프록시), Solapi SMS, Firebase |

## 주요 기능

### 금융 서비스
- PIN 기반 인증 (본인인증 + JWT)
- 계좌 개설/조회, 카드 등록/관리
- QR 결제 (MPM 가맹점 QR 스캔)
- P2P 송금, 출금

### 장부/세무 (핵심)
- 결제 시 간편장부 자동 생성
- MCC 코드 + AI 기반 세목 자동 분류 (3단계 신뢰도)
- 세목 결정은 사용자 본인이 수행 (법적 요건)
- 종합소득세/부가세 자동 계산 및 절세 시뮬레이션
- 세금 캘린더 (신고 마감일 알림)

### 내보내기
- 간편장부 PDF
- 부가세/종합소득세 Excel
- CSV 내보내기

### AI 챗봇
- RAG 기반 세법 지식 답변
- 거래 자동 분류 및 절세 추천

## 빌드 및 실행

### 로컬 개발 (Docker Compose)

```bash
# 인프라 기동 (PostgreSQL, Redis, AI)
GMS_API_KEY=<키> AES_ENCRYPTION_KEY=<키> docker compose up -d

# Backend
cd BE && ./gradlew bootRun

# Android
Android Studio에서 FE/ 프로젝트 열기 → Run
```

### Firebase 설정 (Android)

`FE/app/google-services.json` 은 저장소에 포함되지 않습니다. 빌드 시
`google-services.json.template` 과 아래 값으로 자동 생성됩니다.

| 변수 | 설명 |
| --- | --- |
| `FIREBASE_API_KEY` | Firebase Android API 키 |
| `FIREBASE_PROJECT_NUMBER` | 프로젝트 번호 |
| `FIREBASE_PROJECT_ID` | 프로젝트 ID |
| `FIREBASE_APP_ID` | Android 앱 ID (`1:<번호>:android:<해시>`) |
| `FIREBASE_STORAGE_BUCKET` | 스토리지 버킷 |

값은 Firebase 콘솔 → 프로젝트 설정 → 내 앱에서 확인할 수 있습니다.
환경변수로 넘기거나, 로컬 개발 시에는 `FE/local.properties` 에 적어두면 됩니다.

```properties
# FE/local.properties (git 추적 대상 아님)
FIREBASE_API_KEY=...
FIREBASE_PROJECT_NUMBER=...
FIREBASE_PROJECT_ID=...
FIREBASE_APP_ID=...
FIREBASE_STORAGE_BUCKET=...
```

```bash
# CI 등 환경변수로 주입하는 경우
cd FE && FIREBASE_API_KEY=... FIREBASE_PROJECT_ID=... ./gradlew assembleDebug
```

### 운영 배포

Jenkins Pipeline으로 자동 빌드/배포됩니다. 상세 내용은 [포팅 매뉴얼](exec/포팅_매뉴얼.md)을 참고하세요.

## API 엔드포인트

| 도메인 | 주요 엔드포인트 |
|--------|---------------|
| 인증 | `POST /api/auth/login`, `/verify-identity`, `/setup-pin` |
| 계좌 | `GET/POST /api/banking/accounts` |
| 카드 | `GET/POST /api/cards`, `POST /api/cards/{id}/deposit` |
| 결제 | `POST /api/payments/authorize`, `/qr` |
| 장부 | `GET/POST /api/book-entries`, `PATCH /{id}/confirm` |
| 세목분류 | `POST /api/classification` |
| 세금 | `GET /api/tax-estimation`, `/api/tax-calendar/deadlines` |
| 내보내기 | `GET /api/export/book-entries`, `/vat`, `/income-tax` |
| 송금 | `POST /api/transfers/p2p`, `/withdraw` |

## 팀 (C203)

| 이름 | 역할 |
|------|------|
| 은태현 | 팀장 |

## 문서

- [포팅 매뉴얼](exec/포팅_매뉴얼.md)
- [Export API 문서](docs/export-api-docs.md)
- [기획서](planning.md)
