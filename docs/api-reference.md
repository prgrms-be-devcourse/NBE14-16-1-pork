# API 명세 및 알림 이벤트

[← 프로젝트 README](../README.md) · [문서 목차](README.md)

> 기준: 2026-12-02, [main 스냅샷 `a280ceb`](https://github.com/prgrms-be-devcourse/NBE14-16-1-pork/commit/a280ceb403fe086a6c95763ddf5ac52a6804b3dc). 코드와 설정 기준이며 배포 상태와는 구분합니다.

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
| GET | /orders | 이메일로 주문 내역 조회 | email (필수) |
| GET | /orders/{orderId} | 고객 주문 상세 | orderId |
| PUT | /orders/{orderId} | 고객 주문 수정 | orderId, address, postcode, items |
| PATCH | /orders/{orderId} | 고객 주문 취소 | orderId (요청 본문 없음) |
| GET | /admin/orders | 관리자 주문 목록·검색·페이지네이션 | page, keyword, status, startDate, endDate (선택) |
| GET | /admin/orders/{orderId} | 관리자 주문 상세 | orderId |
| GET | /admin/shipments | 관리자 배송 목록 | cutoffDate (선택) |
| GET | /admin/shipments/{shipmentId} | 관리자 배송 상세 및 상품별 합산 수량 | shipmentId |

관리자 주문 목록은 1부터 시작하는 10건 단위 페이지를 제공하고 주문 생성 시각·주문 ID 내림차순으로 정렬합니다. 검색 조건은 AND로 적용하며 시작일·종료일은 양 끝을 포함합니다. 키워드는 이메일·상품명 일부 또는 숫자 주문번호(# 접두사 허용)를 검색합니다. 배송 목록의 현재 구현은 집계 마감일 내림차순, 동일 집계일에서는 배송 ID 오름차순으로 정렬합니다. 팀 API 명세(S-001)의 동일 집계일 배송 ID 내림차순과 차이가 있으므로 정렬 기준은 후속 확인 대상입니다.

### 상품 API 상세

- 고객 상품 목록·상세: ProductResponse의 productId, name, price, description, imageUrl.
- 관리자 상품 목록: 위 필드에 isDeleted, createdAt, updatedAt이 추가됩니다. isDeleted를 생략하면 전체, false이면 판매 중, true이면 삭제 상품을 조회합니다.
- 등록 및 수정 요청: name, price, description, imageUrl. 수정은 PUT 전체 교체이며 description, imageUrl 생략 또는 null 입력 시 해당 값이 지워집니다.
- 등록은 HTTP 201과 ProductResponse, 수정은 HTTP 200과 ProductResponse, 삭제는 HTTP 200과 content: null을 반환합니다.

### 관리자 주문 API 상세

- 목록 응답의 content: orders, page, size, totalElements, totalPages. 페이지 번호는 1부터, size는 10으로 고정됩니다.
- 상세 응답 AdminOrderDetailResponse: orderId, email, address, postcode, status, totalPrice, shipmentId, cutoffDate, items (productId, productName, quantity, unitPrice), createdAt, updatedAt.
- 배송 조회 API는 주문 조회와 분리되며 배송 ID로 연결된 주문과 상품별 합산 수량을 조회합니다.

### 고객 주문 API 상세

요청·응답 필드명은 main의 OrderController, OrderCreateRequest, OrderUpdateRequest, OrderCreateResponse, OrderHistoryResponse, OrderResponse를 기준으로 합니다.

**POST /api/v1/orders** — HTTP 201. 주문 금액과 집계일은 서버가 계산합니다.

```json
{
  "email": "demo@example.com",
  "address": "테스트시 테스트로 1",
  "postcode": "01234",
  "items": [{"productId": 1, "quantity": 2}]
}
```

예시 응답 (상품 1의 단가가 5,000원이라고 가정):

```json
{
  "code": 200,
  "message": null,
  "content": {
    "orderId": 1,
    "email": "demo@example.com",
    "totalPrice": 10000,
    "status": "PENDING",
    "shipmentId": null,
    "cutoffDate": "2026-12-02",
    "createdAt": "2026-12-02T13:59:59+09:00"
  }
}
```

**GET /api/v1/orders?email=demo%40example.com** — HTTP 200. content는 배열이며 각 항목은 orderId, createdAt, representativeProductName, otherItemCount, address, totalPrice, status, cutoffDate입니다. 일치하는 주문이 없으면 빈 배열입니다.

**GET /api/v1/orders/{orderId}** — HTTP 200. 아래 OrderResponse 필드를 반환합니다.

| 필드 | 설명 |
| --- | --- |
| orderId, email, address, postcode | 주문 및 배송 정보 |
| status, totalPrice, shipmentId, cutoffDate | 상태, 금액, 선택적 배송 ID, 마감일 |
| items | productId, productName, quantity, unitPrice를 포함하는 배열 |
| createdAt, updatedAt | 생성·수정 일시 |

**PUT /api/v1/orders/{orderId}** — HTTP 200, OrderResponse. 이메일은 수정 대상이 아니며 요청의 상품 목록으로 주문을 교체합니다.

```json
{
  "address": "테스트시 테스트로 2",
  "postcode": "01234",
  "items": [{"productId": 1, "quantity": 1}]
}
```

**PATCH /api/v1/orders/{orderId}** — HTTP 200, `{"code":200,"message":null,"content":null}`. 별도 요청 본문 없이 접수 주문을 취소합니다. 상태·마감 및 가격 규칙은 [비즈니스 규칙](business-rules.md)을 참고하세요.

### 배송 조회 응답 필드

- 목록: shipmentId, email, address, postcode, cutoffDate, orderCount.
- 상세: shipmentId, email, address, postcode, cutoffDate, orders (orderId, totalPrice), items (productId, productName, totalQuantity).
- 배송 목록의 집계일 미지정은 전체 조회입니다. 해당 배송이 없으면 상세 조회는 40403입니다.

### 주요 오류 코드

| Code | HTTP Status | 의미 |
| --- | --- | --- |
| 40001 | 400 | 잘못된 요청 또는 형식 |
| 40002 | 400 | 잘못된 이메일 |
| 40003 | 400 | 잘못된 수량 또는 금액 계산 범위 초과 |
| 40004 | 400 | 잘못된 상품 가격 |
| 40005 | 400 | 잘못된 조회 기간 |
| 40006 | 400 | 잘못된 페이지 정보 |
| 40007 | 400 | 잘못된 주문 상태 |
| 40101 | 401 | 인증 필요 (공통 코드 정의) |
| 40301 | 403 | 권한 없음 (공통 코드 정의) |
| 40401 | 404 | 상품 없음 |
| 40402 | 404 | 주문 없음 |
| 40403 | 404 | 배송 정보 없음 |
| 40901 | 409 | 삭제된 상품 |
| 40902 | 409 | 이미 취소된 주문 |
| 40903 | 409 | 주문 마감 경과 |
| 40904 | 409 | 유효하지 않은 주문 상태·동시 변경 충돌 |
| 50001 | 500 | 서버 내부 오류 |

일반 Spring 4xx 오류는 실제 HTTP 상태를 유지한 채 공통 코드 40001을 사용하며, 401/403은 별도 공통 코드가 있습니다. 이 코드 정의 자체가 인증·인가 기능 구현을 의미하지는 않습니다.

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

연결하면 공통 응답 형식(`{code, message, content}`) 없이 아래 이벤트가 이어서 옵니다. 최초 connect의 data는 문자열이고, 업무 이벤트의 data는 JSON이며 날짜·시간 형식은 일반 API와 같습니다.

| 이벤트 | 보내는 시점 | data 예시 |
| --- | --- | --- |
| connect | 연결 직후 | `connected` |
| order-created | 주문 생성 커밋 후 | `{"orderId":33,"email":"a@b.com","totalPrice":10000,"createdAt":"2026-12-01T16:13:20+09:00"}` |
| order-updated | 주문 수정 커밋 후 | `{"orderId":33,"email":"a@b.com","previousTotalPrice":10000,"totalPrice":15000}` |
| order-canceled | 주문 취소 커밋 후 | `{"orderId":33,"email":"a@b.com","totalPrice":10000}` |
| shipments-merged | 배송 집계 커밋 후 (마감 대상 중 이번 실행에서 처리한 주문이 1건 이상일 때) | `{"cutoffDate":"2026-12-02","orderCount":5,"shipmentCount":3,"totalPrice":50000}` |
| (주석) `:heartbeat` | 30초마다 | 연결 유지용이며 브라우저 EventSource는 이벤트로 받지 않음 |

- 롤백된 변경은 알림을 보내지 않으며, 알림 전송은 비동기로 처리해 주문 처리·배송 집계가 기다리지 않습니다.
- 연결은 30분 후 서버가 닫고, 브라우저 EventSource가 자동으로 다시 연결합니다.
- 연결 목록은 서버 메모리에 보관하므로 서버가 여러 대면 각 서버에 연결된 관리자에게만 전달됩니다.
- 관리자 화면(PORK-40, PORK-54)은 알림을 오른쪽 아래 팝업으로 띄우고, 사이드바에 연결 상태(연결됨·다시 연결 중·끊김)를 표시합니다.

## Discord Webhook (외부 전송)

SSE와 동일한 네 가지 업무 이벤트를 받아 Discord 채널에 임베드 카드를 전송합니다. 클라이언트가 호출하는 신규 REST API는 아닙니다.

| 이벤트 | 표시 내용 | 색 |
| --- | --- | --- |
| 새 주문 | 주문 ID, 일부 가림 이메일, 총액, 주문 시각 | 초록 |
| 주문 수정 | 주문 ID, 일부 가림 이메일, 수정 전후 금액 | 파랑 |
| 주문 취소 | 주문 ID, 일부 가림 이메일, 취소 금액 | 빨강 |
| 배송 집계 | 집계일, 주문 건수 → 이번 처리의 배송 그룹 수, 총 주문 금액 | 갈색 |

- 환경변수 DISCORD_WEBHOOK_URL 값이 없으면 비활성화합니다.
- 연결과 읽기 시간 제한은 각각 3초입니다.
- 저장이 커밋된 뒤 비동기 전송하며, 전송 실패가 주문 또는 배송 집계 트랜잭션을 롤백하지 않습니다.
- 재전송 보장이나 외부 알림 전달 보장을 제공하지 않습니다. 비밀값은 문서, 코드 및 로그에 기록하지 않습니다.

## 보안 및 계약 확인

이메일·주문 ID만으로 고객 주문을 조회·변경할 수 있는 학습용 범위입니다. 현재 사용자 인증·주문 소유권 검증·관리자 접근 제어가 없으므로 운영 서비스의 권한 모델로 간주하지 않습니다. 실제 개인정보 대신 테스트 데이터만 사용하세요.

정확한 전 필드·검증 스키마는 [Swagger UI](http://localhost:8080/swagger-ui.html)와 소스 DTO를 기준으로 합니다. 응답 예시는 설명용이며 현재 DB의 실측값이 아닙니다.
