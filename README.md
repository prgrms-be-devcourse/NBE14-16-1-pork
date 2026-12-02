# ☕ Grids & Circles

**로컬 카페의 커피 원두 주문 및 관리 서비스**

Grids & Circles는 고객이 회원가입 없이 커피 원두를 주문하고, 관리자가 상품과 주문 및 배송 그룹을 관리할 수 있도록 설계한 웹 서비스입니다.

매일 오후 2시를 기준으로 주문을 집계하고, 동일 고객의 동일 집계 기간·동일 배송지 주문을 하나의 배송 단위로 묶는 것이 핵심입니다. 개별 주문 이력과 주문 당시 상품 가격은 그대로 보존합니다. 심화 기능으로 기존 주문 데이터를 활용한 관리자 매출 및 인기 원두 판매량 통계를 제공합니다.

> 프로그래머스 백엔드 데브코스 1차 팀 프로젝트
>
> 팀: 삼겹살 | 개발 기간: 2026.11.26 ~ 2026.12.03

## 1. 프로젝트 목표

- Java와 Spring Boot 기반 REST API 설계 및 CRUD 구현
- Spring Data JPA 기반 관계형 데이터베이스 설계 및 연동
- React 기반의 고객·관리자 화면 구현 및 API 연동
- 오후 2시 주문 집계 및 배송 그룹 병합 비즈니스 로직 구현
- 기존 주문 데이터를 활용한 매출·판매량 통계 조회 및 시각화
- GitHub Flow, 코드 리뷰, 공통 컨벤션을 통한 협업 경험

## 2. 주요 기능 및 개발 범위

PORK-41 매출 통계와 PORK-42 인기 원두 통계는 main에 병합되었으며, PORK-43 관리자 통계 대시보드는 이번 변경에 포함됩니다.

### 기본 기능

| 영역 | 기능 | 백엔드 | 프론트엔드 |
| --- | --- | --- | --- |
| 고객 상품 | 판매 중인 원두 목록·상세 조회 | 구현 완료 | 목록·상품 선택 구현, 별도 상세 화면 미구현 |
| 장바구니 | 상품 선택, 수량 합산, 제거, 예상 금액 확인 | 주문 생성 시 검증·계산 | 구현 완료 (React Context) |
| 주문 | 이메일 기반 고객 식별, 주문 접수·상세 조회, 집계일 안내, 이메일로 주문 내역 조회, 마감 전 주문 수정·취소 | 구현 완료 | 주문서·주문 완료 화면 구현 완료, 주문 내역 화면 작업 중 |
| 상품 관리 | 상품 등록·조회·수정·논리적 삭제 | 구현 완료 | 관리 목록 및 등록·수정·삭제 구현 완료 |
| 배송 관리 | 오후 2시 마감 기준 자동 집계, 동일 고객·배송지별 병합, 배송 목록·상세 조회 | 구현 완료 | 주문·배송 관리 화면 작업 중 |
| 운영 관리 | 관리자 주문 목록·상세 조회 | 구현 완료 | 주문·배송 관리 화면 작업 중 |

- 주문·배송 관리 화면은 PORK-19에서 진행 중입니다 (PR #33 리뷰 중).
- 고객 주문 내역 화면은 PORK-45, 주문 취소 버튼은 PORK-47, 주문 수정 화면은 PORK-49에서 진행 중입니다.
- 별도 회원가입·로그인·인증 및 인가, 실제 결제 시스템 및 택배 배송 추적은 기본 구현 범위에 포함하지 않습니다. 결제하기 버튼은 주문 접수를 의미합니다.
- 이메일은 고객 구분용이며 인증 수단이 아닙니다. 현재 학습용 서비스에는 주문 소유권 검증과 관리자 접근 제어가 없으므로 운영 환경에 그대로 공개하지 않습니다.

### 심화 기능

| 기능 | 주요 내용 | 상태 |
| --- | --- | --- |
| 관리자 주문 검색·페이지네이션 | 이메일·상품명·주문번호 검색, 상태·주문일 필터, 10건 단위 서버 페이징 | 백엔드 구현 완료 (PORK-17, PORK-32) |
| 핵심 도메인 테스트 | 14시 경계, 배송 그룹 병합, 누락 복구, 중복 집계 방지 | 구현 완료 (PORK-21, PORK-22, PORK-25) |
| 관리자 매출 통계 | 일별·월별 매출, 총 주문 건수, 평균 주문 금액 | 구현 완료 (PORK-41) |
| 인기 원두 TOP 3 | 조회 기간 내 상품별 판매 수량 순위 | 구현 완료 (PORK-42) |
| 관리자 통계 대시보드 | 조회 기간·집계 단위 선택, 요약 카드, 매출 차트, 인기 원두 순위 | 구현 완료 (PORK-43) |
| 관리자 Discord 알림 | 신규 주문·주문 수정·주문 취소·배송 집계(주문 수→배송 수, 총 주문 금액)를 커밋 후 Spring Event로 비동기 전송, 전송 실패·지연이 업무 처리에 영향 없음 | 구현 완료 (PORK-53) |
| 관리자 실시간 알림 (SSE) | 관리자 화면 어디서든 신규 주문·주문 수정·주문 취소·배송 집계를 커밋 후 SSE로 받아 팝업 표시, 사이드바에 연결 상태 표시, 끊기면 자동 재연결 | 구현 완료 (PORK-39, PORK-40, PORK-54) |

배송 집계 현황 통계는 후속 확장 범위로 분리합니다. 재고 관리, 클라우드 배포 등은 팀의 담당 범위 및 실제 진행 상황에 따라 별도로 갱신합니다.

## 3. 핵심 비즈니스 규칙

### 주문 집계 및 배송 병합

모든 비즈니스 시각은 한국 표준시(KST, Asia/Seoul)를 기준으로 합니다.

- 전날 14:00 이상부터 당일 14:00 미만까지의 주문은 당일 집계 대상입니다.
- 정확히 14:00:00에 접수된 주문부터 다음 집계일에 포함합니다.
- 주문 접수 시 집계 마감일(cutoffDate)을 계산하여 저장합니다.
- 같은 이메일, 집계 마감일, 배송 주소 및 우편번호를 가진 유효 주문을 하나의 배송 그룹으로 묶습니다.
- 동일 이메일이더라도 배송 주소 또는 우편번호가 다르면 별도로 처리합니다.
- 신규 집계 대상은 마감 시각이 지난 PENDING 상태의 미집계 주문입니다. 취소되었거나 이미 배송에 연결된 주문은 제외합니다.
- 스케줄러는 매분 실행하여 도래한 집계 마감일을 조회합니다. 이전에 누락된 주문도 다음 실행에서 집계할 수 있습니다.
- 집계일별로 트랜잭션을 분리합니다. 특정 집계일 처리 실패 시 다른 집계일 처리를 계속하고, 실패한 주문은 다음 실행에서 다시 조회할 수 있습니다.
- 기존 배송 그룹 재사용, 미집계 주문 조회 조건, 배송 그룹 유니크 제약조건을 통해 중복 집계를 방지합니다.
- 주문이 배송 그룹에 연결되면 상태가 PENDING에서 CONFIRMED로 변경됩니다. 여기서 CONFIRMED는 집계 완료를 뜻하며 실제 택배 배송 완료와는 다릅니다.

| 주문 접수 시각 예시 (KST) | 집계 마감일 |
| --- | --- |
| 2026.11.27 13:59:59 | 2026.11.27 |
| 2026.11.27 14:00:00 | 2026.11.28 |

### 주문 이력 및 가격 보존

- 주문 금액은 서버에서 상품의 주문 당시 단가와 수량을 기반으로 계산합니다.
- 같은 상품이 한 주문에 여러 번 포함되면 수량을 합산합니다.
- 주문 당시 단가는 주문 상세에 별도로 저장하며, 이후 상품 가격이 변경되어도 기존 주문 금액과 단가는 유지됩니다.
- 상품 삭제는 논리적 삭제 방식으로 처리합니다. 삭제된 상품은 신규 주문할 수 없으나 기존 주문 기록은 유지합니다.
- 개별 주문은 집계 후에도 삭제되거나 하나의 주문 행으로 합쳐지지 않습니다.
- 배송 상세 조회 시 배송에 연결된 개별 주문과 상품별 합산 수량을 제공합니다.
- 우편번호는 5자리 숫자로 검증합니다.
- 주문 상태는 PENDING, CONFIRMED, CANCELED로 정의합니다. 마감 전 PENDING 주문만 수정·취소할 수 있습니다.

### 관리자 통계 (심화)

- 매출과 주문 건수는 배송 집계 마감일이 아닌 주문 접수 시각(createdAt)을 기준으로 KST 달력 날짜별로 집계합니다.
- 조회 시작일과 종료일을 모두 포함합니다. 내부 조회 범위는 시작일 00:00 이상, 종료일 다음 날 00:00 미만입니다.
- PENDING과 CONFIRMED 상태의 유효 주문을 집계하며 취소 주문(CANCELED)은 제외합니다.
- 매출액은 주문 당시 단가와 수량으로 계산되어 저장된 주문 총액(totalPrice)의 합계입니다. 상품의 현재 가격을 사용하지 않습니다.
- 총 주문 건수는 배송 그룹 수나 주문 상품 행 수가 아닌 개별 유효 주문 수입니다.
- 매출·주문 수를 집계할 때 주문 상품을 조인하여 주문 총액과 건수가 중복 집계되지 않도록 합니다.
- 평균 주문 금액은 총 매출액을 총 주문 건수로 나누어 원 단위로 반올림합니다. 유효 주문이 없으면 0원입니다.
- DAILY(기본값)는 일별, MONTHLY는 달력 월별 집계입니다. 월별 집계에서도 실제 조회 기간에 속한 주문만 포함합니다.
- 주문이 없는 날짜 또는 월은 매출액과 주문 수를 0으로 보정하고, 집계 단위 순으로 오름차순 반환합니다.
- 매출 및 주문 건수의 합계에는 Long 타입을 사용합니다. 한 번에 조회할 수 있는 매출 통계 기간은 양 끝을 포함해 최대 366일입니다.

실제 결제 시스템이 연동되어 있지 않으므로 이 서비스의 매출액은 유효 주문 금액을 의미합니다.

**인기 원두 TOP 3 (PORK-42):** 동일 기간 기준 유효 주문의 상품별 판매 수량을 합산하고, 판매 수량 내림차순과 상품 ID 오름차순으로 최대 3개를 반환합니다. 삭제된 상품도 기존 유효 주문의 판매 이력에 포함하며 상품명은 현재 저장된 이름을 사용합니다. 조회 결과가 없으면 빈 배열을 반환합니다. 누적 판매 수량에는 Long 범위의 정수를 사용합니다.

통계 전용 Entity나 테이블을 추가하지 않고 기존 데이터를 조회 시점에 집계합니다. 배송 집계와 매출 집계는 기준 시각 및 집계 목적이 다릅니다.

### 주문 내역 조회

회원가입이 없으므로 고객은 주문할 때 입력한 이메일로 자신의 주문을 찾습니다. (`GET /api/v1/orders?email=`)

- 저장된 이메일과 대소문자까지 정확히 같은 주문만 최신 주문부터 반환합니다.
- 주문마다 대표 상품명과 나머지 상품 수("외 N건"), 배송지, 금액, 상태, 집계 마감일을 담습니다.
- 취소된 주문도 목록에 포함하고 상태로 구분합니다.
- 주문이 없으면 빈 목록을, 이메일 형식이 올바르지 않으면 400(40002)을 반환합니다.
- 별도 본인 확인은 하지 않습니다. 이메일만 알면 조회할 수 있는 점은 회원가입 없는 서비스의 알려진 한계입니다.

### 주문 취소

고객은 집계 마감 전까지 주문을 취소할 수 있습니다. (`PATCH /api/v1/orders/{orderId}`)

- 취소해도 주문 행은 지우지 않고 상태만 `CANCELED`로 바꿉니다. 취소된 주문은 배송 집계 대상에서 빠집니다.
- 집계 마감 시각(집계 마감일 14:00)이 지나면 아직 집계 전(`PENDING`)이어도 취소할 수 없습니다. (409, 40903)
- 이미 배송에 묶인 주문(`CONFIRMED`)은 409(40904), 이미 취소된 주문은 409(40902)를 반환합니다.
- 별도 본인 확인은 하지 않습니다. 주문 ID만 알면 취소할 수 있는 점은 회원가입 없는 서비스의 알려진 한계입니다.

### 주문 수정

고객은 집계 마감 전까지 주문 상품, 수량, 배송지를 바꿀 수 있습니다. (`PUT /api/v1/orders/{orderId}`)

- 요청한 상품 목록으로 주문을 통째로 바꿉니다. 목록에서 빠진 상품은 주문에서 지워지고, 같은 상품이 여러 번 오면 수량을 합칩니다.
- 기존 상품의 수량을 그대로 두거나 줄이면 주문 당시 단가를 유지합니다.
- 기존 상품의 수량을 늘리면 그 상품 전체 수량에 현재 가격을 적용하고, 새로 담은 상품도 현재 가격을 적용합니다.
- 삭제된 상품은 그대로 두거나 줄일 수 있지만, 수량을 늘리거나 새로 담으면 409(40901)를 반환합니다.
- 이메일과 집계 마감일은 바뀌지 않습니다. 총액은 다시 계산합니다.
- 취소·마감·배송 확정 여부는 주문 취소와 같은 기준으로 검사합니다.
- 마감 직전 취소·수정과 배송 집계가 같은 주문을 동시에 바꾸면 주문 버전(`@Version`)으로 충돌을 감지해 먼저 저장한 쪽만 반영합니다. 고객 요청이 늦으면 409(40904)를 반환하고, 집계가 늦으면 그 날짜 집계를 롤백한 뒤 다음 실행에서 다시 집계합니다.

## 4. 팀원 및 역할

| 팀원 | 담당 영역 | 주요 책임 |
| --- | --- | --- |
| 정예원 | 상품·재고 | 상품 CRUD, 고객·관리자 상품 화면, 재고 확장 검토 |
| 박민석 | 주문·고객 | 주문 생성·조회, 주문서·완료 화면, 가격 및 주문 상세 관리, 주문 내역 조회·수정·취소 |
| 정원석 | 배송·관리자 통계 | 오후 2시 집계, 주문 병합, 배송 조회, 매출·인기 원두 통계 및 대시보드 |
| 오세찬 | 운영·조회 | 관리자 주문 조회·검색·페이지네이션, 주문·배송 관리 화면, 통계 및 알림 확장 검토 |

담당 영역은 기본 역할과 심화 작업 분담을 함께 나타내며, 모든 항목이 구현 완료되었다는 의미는 아닙니다.

## 5. 기술 스택

버전 기준: 2026.12.01 main 소스 설정 파일.

| 분류 | 기술 |
| --- | --- |
| Backend | Java 21, Spring Boot 4.2.0, Spring MVC, Spring Data JPA, Validation, Lombok |
| Database | H2 (로컬 파일 DB, 테스트 인메모리 DB) |
| Build & Test | Gradle Wrapper 9.9.2, JUnit 5 / JUnit Platform, Mockito, MockMvc |
| API Documentation | springdoc-openapi 3.2.1, Swagger UI |
| Frontend | Next.js 16.4.6 (App Router), React 19.3.0, TypeScript 5.x |
| UI & Styling | Tailwind CSS 4.3.3, shadcn/ui, Radix UI, Figma 디자인 토큰 |
| Runtime & Package | Node.js 24, pnpm 12.21.0 |
| Code Quality | Checkstyle 10.26.1, ESLint, Prettier, EditorConfig |
| Collaboration & CI | Git, GitHub, Jira, GitHub Flow, Husky, lint-staged, commitlint, GitHub Actions |

정확한 의존성 버전은 [backend/build.gradle](backend/build.gradle), [Gradle Wrapper 설정](backend/gradle/wrapper/gradle-wrapper.properties), [frontend/package.json](frontend/package.json) 및 lockfile을 기준으로 합니다.

## 6. 시스템 구성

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
    R --> DB[("H2 Database")]
```

- 고객과 관리자는 하나의 Next.js 애플리케이션에서 서로 다른 라우트를 사용합니다.
- 프론트엔드는 공통 API 함수와 Server Component 및 Server Action을 활용하여 백엔드 REST API와 연동합니다.
- 배송 스케줄러는 마감된 미집계 주문을 조회하고 배송 병합 서비스에 집계일별 처리를 위임합니다.
- 관리자 주문, 매출 및 인기 원두 통계는 관리용 조회 계층을 통해 기존 주문 데이터를 조회합니다. 통계 대시보드는 PORK-43에서 구현합니다.
- 백엔드는 JPA 기반으로 데이터를 관리하며, 테스트 환경은 운영용 로컬 파일 DB와 분리합니다.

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
| orders | order_id, email, address, postcode, status, total_price, cutoff_date, shipment_id | 고객 정보, 개별 주문 총액, 집계일, 배송 연결 |
| order_items | order_item_id, order_id, product_id, quantity, unit_price | 주문 상품, 수량, 주문 당시 단가 |
| shipments | shipment_id, email, address, postcode, cutoff_date | 동일 배송 조건을 충족하는 주문 그룹 |

- 각 테이블은 자동 증가 정수 ID와 생성·수정 시각(created_at, updated_at)을 사용합니다.
- 한 주문은 하나 이상의 주문 상품을 포함하는 것이 도메인 규칙입니다. 주문 상품은 주문과 상품을 각각 참조합니다.
- 주문은 집계 전 shipment_id가 NULL이고, 집계 이후 여러 개별 주문이 동일한 배송 ID를 참조할 수 있습니다.
- shipments의 (email, cutoff_date, address, postcode) 조합에는 유니크 제약조건이 적용됩니다.
- 실제 배송 추적 상태는 별도 컬럼으로 관리하지 않습니다.
- 고객, 장바구니 및 통계 전용 테이블은 추가하지 않습니다.

세부 컬럼과 제약조건은 팀 노션의 ERD 상세 명세서 및 실제 JPA Entity 매핑을 기준으로 합니다.

## 7. 프로젝트 구조

주요 디렉터리만 표시하며, PORK-41 및 후속 티켓의 추가 범위를 주석으로 구분합니다.

```text
NBE14-16-1-pork/
├── backend/
│   ├── src/main/java/com/gridsandcircles/
│   │   ├── BackendApplication.java
│   │   ├── global/             # config, entity, exception, jackson, response
│   │   ├── product/            # 상품 controller, dto, entity, repository, service, init
│   │   ├── order/              # 주문 controller, dto, entity, repository, service
│   │   ├── shipment/           # 배송 controller, dto, entity, repository, service, scheduler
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
│   │   │   │   └── orders/[orderId]/page.tsx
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
│   │   │       ├── orders/              # PORK-19 작업 중
│   │   │       └── statistics/          # 관리자 통계 대시보드 (PORK-43)
│   │   ├── components/ui/
│   │   ├── lib/                        # api, env, cart, products, orders,
│   │   │                               # admin-products, product-form, format, utils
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
└── README.md
```

백엔드는 도메인 중심 패키지(product, order, shipment 및 관리자 통합 조회 영역)를 구성하고, 각 영역 내부에 Controller, Service, Repository, Entity, DTO를 필요한 만큼 분리합니다. 기존 상품 및 배송 관리자 컨트롤러는 각 도메인에 유지합니다.

PORK-41 매출 통계와 PORK-42 인기 원두 조회는 기존 admin 패키지의 Controller, Service, Repository 및 DTO 구조를 확장합니다. 공통 조회 기간 검증을 재사용하고 별도의 통계 Entity나 데이터베이스 테이블은 생성하지 않습니다.

PORK-43은 기존 관리자 레이아웃, 공통 API 요청 함수, Figma 디자인 토큰을 재사용하여 app/admin/statistics 경로에 통계 화면을 구현합니다.

## 8. 로컬 실행 방법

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

위 명령은 Windows PowerShell에서도 사용할 수 있습니다. 저장소 접근 권한이 필요할 수 있습니다.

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
| 관리자 메인 | [http://localhost:3000/admin](http://localhost:3000/admin) | 공통 레이아웃 및 메인 자리 표시 |
| 관리자 상품 목록 | [http://localhost:3000/admin/products](http://localhost:3000/admin/products) | 구현 완료 |
| 관리자 상품 등록 | /admin/products/new | 구현 완료 |
| 관리자 상품 수정 | /admin/products/{productId}/edit | 구현 완료 |
| 관리자 주문·배송 관리 | /admin/orders | PORK-19 작업 중 |
| 관리자 통계 | /admin/statistics | 구현 완료 (PORK-43) |

API 서버 주소는 frontend의 src/lib/env.ts에서 공통 관리하며, src/lib/api.ts에서 /api/v1을 붙이고 ApiResponse의 content를 반환합니다. 환경변수에는 /api/v1을 중복하여 넣지 않습니다.

.env.local은 커밋하지 않습니다. NEXT_PUBLIC_ 환경변수에는 브라우저에 노출되면 안 되는 비밀값을 넣지 않습니다. 백엔드 CORS 기본 허용 출처는 http://localhost:3000 및 http://localhost:5173입니다. 배포 도메인은 배포 시 별도로 설정해야 합니다.

프론트엔드와 백엔드는 각각 별도 터미널에서 실행합니다.

## 9. API 공통 응답 및 주요 엔드포인트

일반 JSON API는 ApiResponse의 공통 형식을 사용합니다.

성공 예시:

```json
{
  "code": 200,
  "message": null,
  "content": {
    "productId": 1
  }
}
```

오류 예시:

```json
{
  "code": 40401,
  "message": "상품을 찾을 수 없습니다.",
  "content": null
}
```

위 응답 데이터는 공통 응답 형식을 설명하기 위한 예시입니다.

- 정상 응답의 code는 200이며, HTTP 상태는 일반 조회·수정·삭제 200, 상품·주문 생성 201로 구분합니다.
- 본문 데이터가 없는 성공 응답은 content: null, 목록 조회 결과가 없는 경우에는 빈 배열(페이지 응답에서는 orders: [])을 사용합니다.
- 비즈니스 오류는 공통 ErrorCode를 사용합니다.
- 날짜(LocalDate)는 yyyy-MM-dd, 날짜·시간(LocalDateTime)은 KST 기준 yyyy-MM-dd'T'HH:mm:ss+09:00 형식으로 응답합니다.
- 세부 요청·응답 및 오류 코드는 백엔드 Controller, DTO, ApiResponse, ErrorCode와 팀 API 명세서의 최종 계약을 기준으로 합니다.
- OpenAPI 문서는 Swagger UI에서 확인할 수 있으며, 구현되지 않은 엔드포인트는 표시되지 않습니다.
- SSE 스트리밍 응답은 공통 응답 형식을 쓰지 않으며, 형식은 [관리자 실시간 알림 API (SSE)](#관리자-실시간-알림-api-sse)에 따로 정리합니다.

### 기본 API

Base Path: `/api/v1`

| Method | Path | 설명 | 주요 요청 |
| --- | --- | --- | --- |
| GET | /products | 판매 중인 상품 목록 | 없음 |
| GET | /products/{productId} | 판매 중인 상품 상세 | productId |
| GET | /admin/products | 관리자 상품 목록 | isDeleted (선택) |
| POST | /admin/products | 상품 등록 | 상품 등록 요청 |
| PUT | /admin/products/{productId} | 상품 수정 | productId, 상품 수정 요청 |
| DELETE | /admin/products/{productId} | 상품 논리 삭제 | productId |
| POST | /orders | 주문 생성 | email, address, postcode, items |
| GET | /orders/{orderId} | 고객 주문 상세 | orderId |
| GET | /admin/orders | 관리자 주문 목록·검색·페이지네이션 | page, keyword, status, startDate, endDate (선택) |
| GET | /admin/orders/{orderId} | 관리자 주문 상세 | orderId |
| GET | /admin/shipments | 관리자 배송 목록 | cutoffDate (선택) |
| GET | /admin/shipments/{shipmentId} | 관리자 배송 상세 및 상품별 합산 수량 | shipmentId |

관리자 주문 목록은 1부터 시작하는 10건 단위 페이지를 제공하고 주문 생성 시각·주문 ID 내림차순으로 정렬합니다. 검색 조건은 AND로 적용하며 시작일·종료일은 양 끝을 포함합니다. 키워드는 이메일·상품명 일부 또는 숫자 주문번호(# 접두사 허용)를 검색합니다. 배송 목록의 현재 구현은 집계 마감일 내림차순, 동일 집계일에서는 배송 ID 오름차순으로 정렬합니다. 팀 API 명세(S-001)의 동일 집계일 배송 ID 내림차순과 차이가 있으므로 정렬 기준은 후속 확인 대상입니다.

주요 오류 코드:

| Code | HTTP Status | 의미 |
| --- | --- | --- |
| 40001 | 400 | 잘못된 요청 또는 형식 |
| 40005 | 400 | 잘못된 조회 기간 |
| 40006 | 400 | 잘못된 페이지 정보 |
| 40007 | 400 | 잘못된 주문 상태 |
| 40401 | 404 | 상품 없음 |
| 40402 | 404 | 주문 없음 |
| 40403 | 404 | 배송 정보 없음 |
| 40901 | 409 | 삭제된 상품 |

### 관리자 통계 API

| Method | API | 설명 | Jira | 상태 |
| --- | --- | --- | --- | --- |
| GET | /api/v1/admin/statistics/sales | 매출 통계 조회 | PORK-41 | 구현 완료 |
| GET | /api/v1/admin/statistics/top-products | 인기 상품 TOP 3 조회 | PORK-42 | 구현 완료 |

#### 매출 통계 조회 (PORK-41)

| Query Parameter | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| startDate | Date | Y | 조회 시작일 (yyyy-MM-dd) |
| endDate | Date | Y | 조회 종료일 (yyyy-MM-dd, 해당 일 포함) |
| period | String | N | DAILY(기본값) 또는 MONTHLY |

요청 예시:

```http
GET /api/v1/admin/statistics/sales?startDate=2026-11-29&endDate=2026-12-01&period=DAILY
```

응답 예시 (HTTP 200):

```json
{
  "code": 200,
  "message": null,
  "content": {
    "totalSales": 30000,
    "totalOrders": 3,
    "averageOrderAmount": 10000,
    "items": [
      { "period": "2026-11-29", "sales": 18000, "orderCount": 2 },
      { "period": "2026-11-30", "sales": 0, "orderCount": 0 },
      { "period": "2026-12-01", "sales": 12000, "orderCount": 1 }
    ]
  }
}
```

매출·주문 건수·평균 주문 금액은 조회 기간 전체의 값입니다. items는 집계 단위별 시계열 데이터이며 DAILY는 yyyy-MM-dd, MONTHLY는 yyyy-MM 형식의 period를 사용합니다. 유효 주문이 없는 구간도 0으로 반환합니다.

필수 날짜 누락, 잘못된 날짜 형식 또는 period 값은 HTTP 400 / 40001, 시작일이 종료일보다 늦거나 조회 기간이 366일을 초과하면 HTTP 400 / 40005입니다.

#### 인기 원두 TOP 3 조회 (PORK-42)

| Query Parameter | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| startDate | Date | Y | 조회 시작일 (yyyy-MM-dd) |
| endDate | Date | Y | 조회 종료일 (yyyy-MM-dd, 해당 일 포함) |

요청 예시:

```http
GET /api/v1/admin/statistics/top-products?startDate=2026-11-29&endDate=2026-12-01
```

응답 예시 (HTTP 200):

```json
{
  "code": 200,
  "message": null,
  "content": [
    {
      "productId": 1,
      "productName": "Columbia Nariño",
      "totalQuantity": 125
    },
    {
      "productId": 2,
      "productName": "Brazil Serra",
      "totalQuantity": 96
    },
    {
      "productId": 3,
      "productName": "Ethiopia Sidamo",
      "totalQuantity": 71
    }
  ]
}
```

- KST 기준 주문 접수일로 집계합니다.
- PENDING 및 CONFIRMED 주문만 포함하며 CANCELED 주문은 제외합니다.
- 판매 수량 내림차순, 상품 ID 오름차순으로 최대 3개를 반환합니다.
- 논리 삭제된 상품의 기존 유효 판매 이력도 포함합니다.
- 판매 이력이 없으면 HTTP 200과 content: []를 반환합니다.
- 조회 기간은 시작일과 종료일을 포함하여 최대 366일입니다.
- 필수 날짜 누락 또는 형식 오류는 HTTP 400 / 40001로 응답합니다.
- 조회 기간 역전 또는 최대 기간 초과는 HTTP 400 / 40005로 응답합니다.
- 인기 원두 조회에는 period 파라미터를 사용하지 않습니다.

관리자 통계 화면은 PORK-43에서 구현했으며, 매출 통계 및 인기 원두 API를 동일 조회 기간으로 연동합니다.

### 관리자 실시간 알림 API (SSE)

| Method | API | 설명 | Jira | 상태 |
| --- | --- | --- | --- | --- |
| GET | /api/v1/admin/notifications/stream | 관리자 실시간 알림 구독 (`text/event-stream`) | PORK-39, PORK-54 | 구현 완료 |

연결하면 공통 응답 형식(`{code, message, content}`) 없이 아래 이벤트가 이어서 옵니다. `data`는 JSON이며, 날짜·시간 형식은 일반 API와 같습니다.

| 이벤트 | 보내는 시점 | data 예시 |
| --- | --- | --- |
| connect | 연결 직후 | `connected` |
| order-created | 주문 생성 커밋 후 | `{"orderId":33,"email":"a@b.com","totalPrice":10000,"createdAt":"2026-12-01T16:13:20+09:00"}` |
| order-updated | 주문 수정 커밋 후 | `{"orderId":33,"email":"a@b.com","previousTotalPrice":10000,"totalPrice":15000}` |
| order-canceled | 주문 취소 커밋 후 | `{"orderId":33,"email":"a@b.com","totalPrice":10000}` |
| shipments-merged | 14시 배송 집계 커밋 후 (묶인 주문이 1건 이상일 때) | `{"cutoffDate":"2026-12-02","orderCount":5,"shipmentCount":3,"totalPrice":50000}` |
| (주석) `:heartbeat` | 30초마다 | 연결 유지용이며 브라우저 EventSource는 이벤트로 받지 않음 |

- 롤백된 변경은 알림을 보내지 않으며, 알림 전송은 비동기로 처리해 주문 처리·배송 집계가 기다리지 않습니다.
- 연결은 30분 후 서버가 닫고, 브라우저 EventSource가 자동으로 다시 연결합니다.
- 연결 목록은 서버 메모리에 보관하므로 서버가 여러 대면 각 서버에 연결된 관리자에게만 전달됩니다.
- 관리자 화면(PORK-40, PORK-54)은 알림을 오른쪽 아래 팝업으로 띄우고, 사이드바에 연결 상태(연결됨·다시 연결 중·끊김)를 표시합니다.

## 10. 테스트 및 코드 품질 검사

### Backend

backend 디렉터리에서 실행합니다.

```bash
./gradlew test
./gradlew clean build
```

Windows PowerShell:

```powershell
.\gradlew.bat test
.\gradlew.bat clean build
```

전체 build는 컴파일, 테스트 및 Checkstyle 검사를 포함합니다. Checkstyle은 현재 main 소스 세트에 적용되고 경고를 허용하지 않습니다(maxWarnings = 0).

테스트 프로파일은 [application-test.yml](backend/src/test/resources/application-test.yml)의 인메모리 H2(ddl-auto: create-drop)를 사용합니다. 테스트 프로파일에서는 배송 스케줄링 및 초기 상품 등록을 비활성화하여 DB와 실행 시간에 의존하지 않는 검증을 지원합니다. 테스트에서 스케줄러의 집계 메서드를 직접 호출하는 것은 가능합니다.

| 테스트 영역 | 주요 검증 |
| --- | --- |
| 상품 | CRUD, 논리 삭제, 가격·이미지 주소 검증, 공통 예외 응답 |
| 주문 | 수량·이메일·우편번호 검증, 주문 당시 단가 보존, 주문 생성·상세 조회, 마감 전 수정·취소, 수정·취소와 배송 집계 동시 변경 충돌 |
| 배송 | 13:59:59 / 14:00:00 경계, 마감일 계산, 그룹 병합, 누락 주문 복구, 날짜별 실패 격리, 중복 집계 방지, 목록·상세 조회 |
| 관리자 주문 | 페이징·정렬, 검색·상태·기간 필터, 중복 주문 방지 및 예외 응답 |
| 관리자 매출 통계 (PORK-41) | 날짜 범위 경계, 취소 주문 제외, Long 집계, 중복 집계 방지, 일별·월별 보정, 평균 주문 금액, 기간·형식 검증, MockMvc 공통 응답 및 CORS |
| 인기 원두 통계 (PORK-42) | 판매량 합산, TOP 3 제한, 동률 정렬, 취소 제외, 논리 삭제 이력, Long 판매량, 공통 날짜 검증, 빈 배열, Swagger 및 CORS |
| 날짜·시간 공통 처리 | KST 직렬화·역직렬화, 잘못된 날짜 거부 |

Gradle 테스트 결과는 backend/build/reports/tests/test/index.html에서 확인할 수 있고, Checkstyle 결과는 backend/build/reports/checkstyle/main.html에서 확인할 수 있습니다.

### Frontend

frontend 디렉터리에서 실행합니다.

```bash
pnpm format:check
pnpm lint
pnpm typecheck
pnpm build
```

[Frontend CI](.github/workflows/frontend-ci.yml)는 frontend 관련 변경 또는 해당 워크플로 변경이 포함된 main 대상 PR 및 main push에서 위 검사를 실행합니다. [Backend CI](.github/workflows/backend-ci.yml)는 backend 관련 변경 또는 해당 워크플로 변경이 포함된 main 대상 PR 및 main push에서 Gradle 빌드, Checkstyle 및 테스트를 실행합니다.

API 실서버 연동은 Swagger UI 또는 HTTP 클라이언트를 활용해 확인합니다. 기존 로컬 DB 및 운영 데이터와 별도의 테스트 환경에서 검증합니다.

## 11. 협업 방식

- GitHub Flow 기반으로 main에서 작업 브랜치를 생성합니다.
- 직접 main에 push하지 않고 Pull Request를 생성하여 리뷰합니다.
- Jira 이슈 하나당 하나의 브랜치와 PR을 사용합니다.
- 합의된 팀 커밋 메시지·PR 규칙을 지키고 Squash and merge로 병합합니다.
- 브랜치 및 커밋·PR 상세 규칙은 [CONTRIBUTING.md](.github/CONTRIBUTING.md)를 기준으로 합니다.
- [Jira 연동 워크플로](.github/workflows/jira-sync.yml)는 브랜치·PR 제목의 티켓을 바탕으로 상태 및 관련 링크를 갱신하도록 구성되어 있습니다.
- Java 코딩 컨벤션과 IntelliJ 설정은 [Backend README](backend/README.md)를 참고합니다.
- 프론트엔드 환경변수, 디자인 토큰 및 코드 품질 도구는 [Frontend README](frontend/README.md)를 참고합니다.

## 12. 프로젝트 문서

| 문서 | 위치 |
| --- | --- |
| 백엔드 개발 가이드 | [backend/README.md](backend/README.md) |
| 프론트엔드 개발 가이드 | [frontend/README.md](frontend/README.md) |
| 협업 규칙 | [.github/CONTRIBUTING.md](.github/CONTRIBUTING.md) |
| PR 템플릿 | [.github/PULL_REQUEST_TEMPLATE.md](.github/PULL_REQUEST_TEMPLATE.md) |
| 요구사항, 비즈니스 규칙, ERD, API 명세, WBS, 패키지 구조, 와이어프레임 | 팀 노션 |

## 13. 향후 업데이트

- 관리자 통계 대시보드의 최종 시연 자료를 준비합니다.
- 실제 배포 환경에서 매출 및 인기 원두 통계의 동작을 검증합니다.
- 관리자 주문·배송 관리 화면은 관련 PR 병합 후 구현 상태를 갱신합니다.
- 배송 집계 현황 통계는 별도 후속 범위로 검토합니다.
- 각 도메인 구현이 완료되면 실제 구현 기능과 API를 기준으로 프로젝트 상태를 업데이트합니다.
- 최종 ERD 이미지, 고객·관리자 화면 스크린샷과 시연 자료를 추가합니다.
- 선택 기능과 클라우드 배포 주소는 실제 구현 또는 배포가 검증된 경우에만 추가합니다.
