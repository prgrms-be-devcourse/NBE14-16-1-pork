# 로컬 실행 및 배포 확인 가이드

[← 프로젝트 README](../README.md) · [문서 목차](README.md)

> 기준: 2026-12-02, [main 스냅샷 `a280ceb`](https://github.com/prgrms-be-devcourse/NBE14-16-1-pork/commit/a280ceb403fe086a6c95763ddf5ac52a6804b3dc). 코드와 설정 기준이며 배포 상태와는 구분합니다.

### 8-1. 사전 준비

- JDK 21
- Node.js 24
- pnpm 12.21.0
- Git

Gradle은 저장소에 포함된 Wrapper를 사용하므로 별도 설치가 필요하지 않습니다.

### 8-2. 저장소 복제 및 공통 도구 설치

```bash
git clone https://github.com/prgrms-be-devcourse/NBE14-16-1-pork.git
cd NBE14-16-1-pork
pnpm install
```

위 명령은 Windows PowerShell에서도 사용할 수 있습니다. 저장소가 공개되어 있습니다. 변경 사항 push는 별도의 권한이 필요합니다.

루트의 pnpm install은 Husky, lint-staged, commitlint 등 공통 협업 도구를 설정합니다. 백엔드 작업자도 최초 한 번 실행합니다. 기존 저장소가 있다면 다시 복제하지 않고 팀 협업 규칙에 따라 최신 브랜치를 확인합니다.

### 8-3. 백엔드 실행

저장소 루트에서:

```bash
cd backend
./gradlew bootRun
```

Windows PowerShell:

```powershell
cd backend
.\gradlew.bat bootRun
```

| 서비스 | 주소 |
| --- | --- |
| API 서버 | [http://localhost:8080](http://localhost:8080/) |
| Swagger UI | [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) |
| OpenAPI JSON | [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs) |
| H2 콘솔 | [http://localhost:8080/h2-console](http://localhost:8080/h2-console) |

H2 콘솔 접속 설정:

| 항목 | 값 |
| --- | --- |
| JDBC URL | `jdbc:h2:file:./data/gridsandcircles;MODE=MySQL` |
| User Name | `sa` |
| Password | 비워둠 |

관리자 Discord 알림을 받으려면 실행 전에 환경변수 `DISCORD_WEBHOOK_URL`에 Discord 채널의 웹훅 주소를 넣습니다. 값이 없으면 알림을 보내지 않고, 웹훅 주소는 저장소에 커밋하지 않습니다.

백엔드 실행 위치를 backend 폴더로 유지합니다. 기본 설정은 로컬 파일 H2 및 Hibernate ddl-auto: update를 사용하며, 상품 테이블이 비어 있으면 초기 원두 상품 4개를 등록합니다. 로컬 백엔드가 실행되면 배송 스케줄러도 동작할 수 있습니다.

위 설정은 로컬 개발용입니다. 운영 환경에 H2 콘솔, 기본 계정 및 상세 SQL 파라미터 로깅을 그대로 노출하지 않습니다. 기존 데이터를 검증하려는 경우 테스트 DB와 분리하고 임의 삭제·변경하지 않습니다.

### 8-4. 프론트엔드 실행

새 터미널을 열고 저장소 루트에서 다음 명령을 실행합니다.

```bash
cd frontend
pnpm install
test -f .env.local || cp .env.example .env.local
pnpm dev
```

Windows PowerShell:

```powershell
cd frontend
pnpm install
if (-not (Test-Path .env.local)) {
    Copy-Item .env.example .env.local
}
pnpm dev
```

환경변수 복사는 최초 1회만 수행하며 이미 설정된 .env.local은 덮어쓰지 않습니다.

```dotenv
NEXT_PUBLIC_API_BASE_URL=http://localhost:8080
```

| 화면 | 로컬 경로 | 상태 |
| --- | --- | --- |
| 고객 상품 목록·주문서 | [http://localhost:3000](http://localhost:3000/) | 구현 완료 |
| 고객 주문 완료·상세 | /orders/{orderId} | 구현 완료 |
| 고객 주문 내역 조회 | /orders | 구현 완료 |
| 고객 주문 수정 | /orders/{orderId}/edit | 구현 완료 |
| 관리자 메인 | [http://localhost:3000/admin](http://localhost:3000/admin) | /admin/orders로 이동 |
| 관리자 상품 목록 | [http://localhost:3000/admin/products](http://localhost:3000/admin/products) | 구현 완료 |
| 관리자 상품 등록 | /admin/products/new | 구현 완료 |
| 관리자 상품 수정 | /admin/products/{productId}/edit | 구현 완료 |
| 관리자 주문·배송 관리 | /admin/orders | 구현 완료 (PORK-19) |
| 관리자 통계 | /admin/statistics | 구현 완료 (PORK-43) |

API 서버 주소는 frontend의 src/lib/env.ts에서 공통 관리하며, src/lib/api.ts에서 /api/v1을 붙이고 ApiResponse의 content를 반환합니다. 환경변수에는 /api/v1을 중복하여 넣지 않습니다.

.env.local은 커밋하지 않습니다. NEXT_PUBLIC_ 환경변수에는 브라우저에 노출되면 안 되는 비밀값을 넣지 않습니다. 백엔드 CORS 기본 허용 출처는 http://localhost:3000 및 http://localhost:5173입니다. 배포 도메인은 배포 시 별도로 설정해야 합니다.

프론트엔드와 백엔드는 각각 별도 터미널에서 실행합니다.

## 배포 및 안전한 체험

- 팀 공유 서비스 주소: [Grids & Circles](https://grids-and-circles.ledraco.dev/). 이 문서는 main 소스를 기준으로 하며 배포된 커밋, 배포 인프라, 실서버 테스트 결과는 별도 확인이 필요합니다.
- 실제 결제·실제 택배 추적 및 주문 소유권 인증은 구현 범위에 포함하지 않습니다.
- 실서비스에 준하는 인증 및 접근 제어, 환경변수·DB 비밀값 관리, HTTPS, CORS 설정, H2 콘솔 및 SQL 바인딩 로그 비활성화 등을 별도로 검토해야 합니다. 학습용 데모에는 테스트 이메일·주소만 입력합니다.
- Discord Webhook은 환경변수로 설정해야 작동하며, 실제 값은 기록하지 않습니다. SSE는 브라우저에서 API 주소에 직접 연결하므로 배포 환경의 API 주소와 CORS를 확인합니다.

## 개발 가이드 및 협업 규칙

- [Backend README](../backend/README.md) — Java/Spring 설정, 패키지, Checkstyle 및 IntelliJ.
- [Frontend README](../frontend/README.md) — Next.js, 실행 스크립트, 환경변수, 디자인 토큰.
- [CONTRIBUTING](../.github/CONTRIBUTING.md) — 최신 Jira·브랜치·PR·커밋 규칙.

기존 Backend README의 H2 URL 예시에는 MODE=MySQL이 생략되어 있으므로 실제 값은 [application.yml](../backend/src/main/resources/application.yml)을 우선합니다.
