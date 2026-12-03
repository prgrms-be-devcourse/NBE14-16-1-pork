# 시스템 아키텍처 및 ERD

[← 프로젝트 README](../README.md) · [문서 목차](README.md)

> 기준: 2026-12-02, [main 스냅샷 `a280ceb`](https://github.com/prgrms-be-devcourse/NBE14-16-1-pork/commit/a280ceb403fe086a6c95763ddf5ac52a6804b3dc). 코드와 설정 기준이며 배포 상태와는 구분합니다.

## 배포 구성

<img src="images/architecture.png" alt="Grids & Circles 시스템 아키텍처">

- 도메인 DNS는 Cloudflare에서 관리하고, 웹은 Vercel에, API 서버와 MySQL은 Railway에 배포합니다.
- 백엔드 REST API는 Next.js 서버(Server Component, Server Action)에서 호출합니다.
- 관리자 실시간 알림은 관리자 브라우저가 API 서버에 SSE로 직접 연결해 받습니다.
- GitHub 저장소와 연동된 Vercel과 Railway가 자동 배포하고, GitHub Actions는 CI와 Jira 이슈 상태 동기화를 담당합니다.

## 애플리케이션 구조

```mermaid
flowchart LR
    C["고객"] --> FE["Next.js / React"]
    A["관리자"] --> FE
    FE -->|"HTTP REST API"| API
    subgraph BE["Spring Boot"]
        API["REST Controller"] --> S["Product / Order / Shipment Service"]
        API --> AS["Admin Order / Statistics Service"]
        SC["ShipmentScheduler - KST 매분"] --> MS["ShipmentMergeService"]
        S --> R["Spring Data JPA Repository"]
        AS --> R
        MS --> R
    end
    R --> DB[("H2 (local)")]
    S --> E["Spring Event"]
    MS --> E
    E -->|"AFTER_COMMIT + Async"| N["알림 리스너"]
    N -->|"SSE"| A
    N -->|"Webhook"| D["Discord"]
```

- 고객과 관리자는 하나의 Next.js 애플리케이션에서 서로 다른 라우트를 사용합니다.
- 프론트엔드는 공통 API 함수와 Server Component 및 Server Action을 활용하여 백엔드 REST API와 연동합니다.
- 배송 스케줄러는 마감된 미집계 주문을 조회하고 배송 병합 서비스에 집계일별 처리를 위임합니다.
- 관리자 주문, 매출 및 인기 원두 통계는 관리용 조회 계층을 통해 기존 주문 데이터를 조회합니다. 통계 화면은 PORK-43에서 구현했습니다.
- 백엔드는 JPA 기반으로 데이터를 관리하며, 테스트 환경은 로컬 개발용 파일 DB와 분리합니다.

### ERD 요약

```mermaid
erDiagram
    PRODUCTS ||--o{ ORDER_ITEMS : "상품 참조"
    ORDERS ||--|{ ORDER_ITEMS : "주문 상세"
    SHIPMENTS o|--o{ ORDERS : "집계 후 연결"
```

| 테이블 | 주요 컬럼 | 역할 |
| --- | --- | --- |
| products | product_id, name, price, description, image_url, is_deleted | 상품 정보 및 현재 판매 가격 |
| orders | order_id, email, address, postcode, status, total_price, cutoff_date, shipment_id, version | 고객 정보, 개별 주문 총액, 집계일, 배송 연결 |
| order_items | order_item_id, order_id, product_id, quantity, unit_price | 주문 상품, 수량, 주문 당시 단가 |
| shipments | shipment_id, email, address, postcode, cutoff_date | 동일 배송 조건을 충족하는 주문 그룹 |

- 각 테이블은 자동 증가 정수 ID와 생성·수정 시각(created_at, updated_at)을 사용합니다.
- 한 주문은 하나 이상의 주문 상품을 포함하는 것이 도메인 규칙입니다. 주문 상품은 주문과 상품을 각각 참조합니다.
- 주문은 집계 전 shipment_id가 NULL이고, 집계 이후 여러 개별 주문이 동일한 배송 ID를 참조할 수 있습니다.
- shipments의 (email, cutoff_date, address, postcode) 조합에는 유니크 제약조건이 적용됩니다.
- 실제 배송 추적 상태는 별도 컬럼으로 관리하지 않습니다.
- 고객, 장바구니 및 통계 전용 테이블은 추가하지 않습니다.

세부 컬럼과 제약조건은 팀 노션의 ERD 상세 명세서 및 실제 JPA Entity 매핑을 기준으로 합니다.

## 프로젝트 구조

주요 디렉터리만 표시합니다. 세부 파일은 실제 저장소를 참고하세요.

```text
NBE14-16-1-pork/
├── backend/
│   ├── src/main/java/com/gridsandcircles/
│   │   ├── BackendApplication.java
│   │   ├── global/             # config, entity, exception, jackson, response
│   │   ├── product/            # 상품 controller, dto, entity, repository, service, init
│   │   ├── order/              # 주문 controller, dto, entity, repository, service
│   │   ├── shipment/           # 배송 controller, dto, entity, repository, service, scheduler
│   │   ├── notification/       # SSE, Discord, 이벤트 리스너
│   │   └── admin/              # 관리자 주문 및 통계 조회
│   │       ├── controller/     # 관리자 주문 API + 매출·인기 원두 통계 API
│   │       ├── dto/            # 관리자 조회 요청·응답 DTO
│   │       ├── repository/     # 관리자 주문·통계 집계 쿼리
│   │       └── service/        # 관리자 주문 조회·매출·판매량 집계 서비스
│   ├── src/main/resources/
│   │   └── application.yml
│   ├── src/test/
│   │   ├── java/com/gridsandcircles/
│   │   └── resources/application-test.yml
│   ├── gradle/wrapper/
│   ├── build.gradle
│   ├── rule-config/
│   └── README.md
├── frontend/
│   ├── src/
│   │   ├── app/
│   │   │   ├── (customer)/
│   │   │   │   ├── layout.tsx
│   │   │   │   ├── page.tsx             # 고객 상품 목록 + 주문서
│   │   │   │   ├── _components/
│   │   │   │   ├── actions.ts
│   │   │   │   └── orders/             # 조회, 취소, 상세, 수정
│   │   │   │       ├── page.tsx
│   │   │   │       ├── actions.ts
│   │   │   │       └── [orderId]/
│   │   │   │           ├── page.tsx
│   │   │   │           └── edit/page.tsx
│   │   │   └── admin/
│   │   │       ├── layout.tsx           # 공통 관리자 레이아웃
│   │   │       ├── page.tsx
│   │   │       ├── _components/
│   │   │       ├── products/
│   │   │       │   ├── page.tsx
│   │   │       │   ├── new/page.tsx
│   │   │       │   ├── [productId]/edit/page.tsx
│   │   │       │   ├── _components/
│   │   │       │   └── actions.ts
│   │   │       ├── orders/              # 관리자 주문·배송 관리 (PORK-19)
│   │   │       └── statistics/          # 관리자 통계 대시보드 (PORK-43)
│   │   ├── components/ui/
│   │   ├── lib/                        # api, env, cart, products, orders,
│   │   │                               # admin-products, admin-notifications, format, utils
│   │   └── styles/                     # Figma 디자인 토큰
│   ├── .env.example
│   ├── package.json
│   └── README.md
├── .github/
│   ├── CONTRIBUTING.md
│   ├── PULL_REQUEST_TEMPLATE.md
│   └── workflows/
├── .husky/
├── package.json
├── docs/                       # 상세 프로젝트 문서
└── README.md
```

백엔드는 도메인 중심 패키지(product, order, shipment 및 관리자 통합 조회 영역)를 구성하고, 각 영역 내부에 Controller, Service, Repository, Entity, DTO를 필요한 만큼 분리합니다. 기존 상품 및 배송 관리자 컨트롤러는 각 도메인에 유지합니다.

PORK-41 매출 통계와 PORK-42 인기 원두 조회는 기존 admin 패키지의 Controller, Service, Repository 및 DTO 구조를 확장합니다. 공통 조회 기간 검증을 재사용하고 별도의 통계 Entity나 데이터베이스 테이블은 생성하지 않습니다.

PORK-43은 기존 관리자 레이아웃, 공통 API 요청 함수, Figma 디자인 토큰을 재사용하여 app/admin/statistics 경로에 통계 화면을 구현합니다.

## 기술 스택 상세

버전 기준: 2026-12-02 main 스냅샷의 설정 파일.

| 분류 | 기술 |
| --- | --- |
| Backend | Java 21, Spring Boot 4.2.0, Spring MVC, Spring Data JPA, Validation, Lombok |
| Database | H2 (로컬 파일 DB, 테스트 인메모리 DB); MySQL Connector/J 런타임 의존성 포함(운영 DB 확인 아님) |
| Build & Test | Gradle Wrapper 9.9.2, JUnit 5 / JUnit Platform, Mockito, MockMvc |
| API Documentation | springdoc-openapi 3.2.1, Swagger UI |
| Frontend | Next.js 16.4.6 (App Router), React 19.3.0, TypeScript 5.x |
| UI & Styling | Tailwind CSS 4.3.3, shadcn/ui, Radix UI, Figma 디자인 토큰 |
| Runtime & Package | Node.js 24, pnpm 12.21.0 |
| Code Quality | Checkstyle 10.26.1, ESLint, Prettier, EditorConfig |
| Collaboration & CI | Git, GitHub, Jira, GitHub Flow, Husky, lint-staged, commitlint, GitHub Actions |

정확한 의존성 버전은 [backend/build.gradle](../backend/build.gradle), [Gradle Wrapper 설정](../backend/gradle/wrapper/gradle-wrapper.properties), [frontend/package.json](../frontend/package.json) 및 lockfile을 기준으로 합니다.

## 고객·관리자 화면 구성

- 고객 화면: 상품 진열과 공통 주문 패널, 주문 완료, 이메일로 주문 내역 조회, 주문 수정. 데스크톱 주문 패널과 모바일 주문 창을 같은 컴포넌트로 재사용합니다.
- 신규 주문 장바구니는 React Context 및 sessionStorage를 통해 새로고침 시 유지하며, 수정 주문의 장바구니는 별도 메모리 상태로 관리합니다.
- 신규 주문은 현재 판매 중인 상품 및 가격을 기준으로 표시하고, 서버가 최종 금액을 결정합니다.
- 관리자 화면: 주문·배송, 상품, 통계. 공통 레이아웃에 AdminNotifier를 배치하고 SSE 연결 상태와 알림 팝업을 표시합니다. [프론트엔드 개발 가이드](../frontend/README.md)의 디자인 토큰과 라우팅 설명을 함께 참고하세요.

## 이벤트 및 알림 구조

```mermaid
flowchart LR
    O["OrderService"] --> E["Spring Event"]
    M["ShipmentMergeService"] --> E
    E --> C["트랜잭션 커밋"]
    C --> S["SseNotificationListener"]
    C --> D["DiscordNotificationListener"]
    S --> R["SseEmitterRegistry"]
    R --> A["관리자 AdminNotifier"]
    D --> W["DiscordWebhookClient"]
    W --> DC["Discord 채널"]
```

- 리스너는 @TransactionalEventListener(AFTER_COMMIT), @Async를 사용합니다. AsyncConfig에서 비동기 처리를 활성화합니다.
- SSE 연결 목록은 서버 메모리에 유지합니다. 다중 인스턴스 간 브로드캐스트 또는 끊긴 동안의 이벤트 재생을 보장하는 영속 메시지 큐는 도입하지 않았습니다.
- Discord는 환경변수 DISCORD_WEBHOOK_URL을 설정할 때만 전송하고, 연결·응답 시간 제한은 각각 3초입니다. 전송 오류는 예외 종류만 기록해 비밀 URL 노출을 피합니다.

API 이벤트와 페이로드는 [API 명세](api-reference.md#관리자-실시간-알림-api-sse), 로컬 설정은 [실행 가이드](getting-started.md)를 참고하세요.
