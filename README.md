# ☕ Grids & Circles

![Grids & Circles](frontend/public/brand/logo-horizontal.svg)

**로컬 카페를 위한 원두 주문 및 배송 관리 서비스**

> 프로그래머스 백엔드 데브코스 NBE14 1차 프로젝트 · 3팀 pork(삼겹살)
>
> 개발 기간: 2026.11.26 ~ 2026.12.03

[서비스 체험하기](https://grids-and-circles.ledraco.dev/) · [상세 기술 문서](docs/README.md) · [API 명세](docs/api-reference.md)

작은 카페에 여러 번 접수되는 주문을 매일 오후 2시 기준으로 자동 집계하고, 동일 고객의 동일 집계일·배송지 주문을 하나의 배송 그룹으로 묶습니다. 고객은 회원가입 없이 주문하고, 관리자는 상품·주문·배송 및 통계를 한곳에서 확인합니다.

> 학습용 서비스입니다. 실제 결제·택배 배송 추적과 사용자 인증·관리자 접근 제어는 제공하지 않습니다. 체험 시 실제 개인정보 대신 테스트용 정보를 사용해 주세요.

## 주요 기능

| 고객 | 관리자 |
| --- | --- |
| 원두 선택 및 수량 조절, 반응형 주문 패널 | 원두 등록·수정·삭제 |
| 이메일·주소·우편번호로 간편 주문 | 주문 검색·필터·10건 단위 페이지네이션 |
| 배송 시작일 확인 및 이메일로 주문 내역 조회 | 집계된 주문의 배송번호 확인 및 배송 상세 조회 API |
| 집계 마감 전 주문 상품·수량·배송지 수정 및 취소 | 매출 통계 대시보드 및 인기 원두 TOP 3 |
| 장바구니 세션 유지 | SSE 실시간 팝업 및 Discord 알림(웹훅 설정 시) |

## 핵심 기술적 성과

- **배송 자동화:** KST 14시 마감, 동일 고객·집계일·주소·우편번호 병합. 매분 스케줄러로 누락 집계 복구 및 중복 집계 방지.
- **데이터 정합성:** 최초 주문 단가 보존, 논리적 상품 삭제, 트랜잭션 및 낙관적 락(@Version)을 사용한 주문 변경·배송 집계 충돌 처리.
- **운영 통계:** 취소 주문 제외, 일별·월별 유효 주문 금액 및 건수·평균 주문 금액, 인기 원두 TOP 3. 기존 데이터에서 집계하며 통계 테이블은 추가하지 않음.
- **이벤트 알림:** Spring Event + AFTER_COMMIT + @Async로 주문 생성·수정·취소 및 배송 집계 알림을 업무 처리와 분리.
- **테스트와 협업:** 14시 경계·가격·병합·동시성 등 도메인 검증, Jira·GitHub Actions·PR 리뷰 및 공통 코드 컨벤션.

### 오후 2시 기준 주문 집계

| 주문 접수 시각 (KST) | 집계 마감일 |
| --- | --- |
| 12월 2일 13:59:59 | 12월 2일 |
| 12월 2일 14:00:00 | 12월 3일 |

배송 그룹에 연결된 주문은 CONFIRMED로 변경됩니다. 개별 주문과 주문 상세는 보존되며, 실제 택배 배송 완료를 의미하지 않습니다.

## 기술 스택

| 분류 | 기술 |
| --- | --- |
| Backend | Java 21 · Spring Boot 4.2.0 · Spring MVC · Spring Data JPA |
| Database | H2 (로컬 개발·테스트) |
| Frontend | Next.js 16.4.6 · React 19.3.0 · TypeScript · Tailwind CSS · shadcn/ui |
| Test & Docs | Gradle · JUnit 5 · Mockito · MockMvc · Swagger/OpenAPI |
| Collaboration & CI | GitHub Flow · Jira · GitHub Actions · Husky · ESLint · Prettier · Checkstyle |

세부 버전 및 실제 설정은 [아키텍처 문서](docs/architecture.md)를 참고하세요.

## 시스템 구성

```mermaid
flowchart LR
    C["고객"] --> F["Next.js"]
    A["관리자"] --> F
    F -->|"REST API"| B["Spring Boot"]
    B -->|"JPA"| DB[("DB")]
    B --> S["스케줄러 / 배송 집계"]
    S --> DB
    B --> E["Spring Event"]
    S --> E
    E -->|"커밋 후 비동기"| N["SSE / Discord"]
    N --> A
```

```mermaid
erDiagram
    PRODUCTS ||--o{ ORDER_ITEMS : "상품"
    ORDERS ||--|{ ORDER_ITEMS : "주문 상세"
    SHIPMENTS o|--o{ ORDERS : "집계 후 연결"
```

[시스템 아키텍처 및 ERD 상세](docs/architecture.md) · [핵심 비즈니스 규칙](docs/business-rules.md)

## 팀원 및 담당 역할

| 팀원 | 담당 영역 |
| --- | --- |
| 정예원 | 백엔드 초기 환경, 상품 관리·화면, GitHub–Slack 연동, SSE 알림 |
| 박민석 | 고객 주문·화면, 가격 정책, GitHub–Jira 연동, Discord 알림 |
| 정원석 | ERD·API 명세, 배송 집계·병합·조회, 관리자 통계 및 대시보드 |
| 오세찬 | 프론트엔드 초기 환경, 관리자 주문·배송 화면, 고객 UI/UX, CI·배포 |

## 빠른 실행

필수: JDK 21, Node.js 24, pnpm 12.21.0, Git

```bash
git clone https://github.com/prgrms-be-devcourse/NBE14-16-1-pork.git
cd NBE14-16-1-pork
pnpm install
```

각각 별도 터미널에서 실행합니다.

```bash
# Backend (저장소 루트에서)
cd backend
./gradlew bootRun
```

Windows에서는 backend 폴더에서 `.\gradlew.bat bootRun`을 실행합니다.

```bash
# Frontend (저장소 루트에서 별도 터미널)
cd frontend
pnpm install
test -f .env.local || cp .env.example .env.local
pnpm dev
```

고객: [localhost:3000](http://localhost:3000/) · 관리자: [localhost:3000/admin](http://localhost:3000/admin) · [Swagger UI](http://localhost:8080/swagger-ui.html)

Windows PowerShell 환경변수 설정과 백엔드 설정, Discord 웹훅은 [로컬 실행 가이드](docs/getting-started.md)를 참고하세요.

## 상세 문서

| 문서 | 내용 |
| --- | --- |
| [아키텍처 및 ERD](docs/architecture.md) | 시스템·데이터 모델·프로젝트 구조 |
| [비즈니스 규칙](docs/business-rules.md) | 주문·가격·배송·통계 |
| [API 명세](docs/api-reference.md) | REST API 및 SSE·Discord |
| [로컬 실행 가이드](docs/getting-started.md) | 설치·환경변수·라우팅 |
| [테스트 및 품질 검증](docs/testing.md) | 테스트 방법·통합 체크리스트·CI |
| [개발 범위 및 협업](docs/project-scope.md) | 기능 상태·역할·협업·후속 과제 |

개발 가이드: [Backend](backend/README.md) · [Frontend](frontend/README.md) · [CONTRIBUTING](.github/CONTRIBUTING.md)

> 상세 기획·API 설계·WBS는 팀 Notion을 참고하세요. 구현 설명은 GitHub main 기준이며 서비스의 실제 적용 버전은 별도로 확인합니다.
