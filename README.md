<div align="center">

<img src="frontend/public/brand/logo-horizontal.svg" alt="Grids & Circles" width="360">

<h3>로컬 카페를 위한 원두 주문 및 배송 관리 서비스</h3>

<p>
<a href="https://grids-and-circles.ledraco.dev/"><img src="https://img.shields.io/badge/Live_Demo-1F1B18?style=for-the-badge&logo=data%3Aimage%2Fsvg%2Bxml%3Bbase64%2CPHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCA0OCA0OCI%2BPGNpcmNsZSBjeD0iMjQiIGN5PSIyNCIgcj0iMjEiIGZpbGw9Im5vbmUiIHN0cm9rZT0iI2ZmZiIgc3Ryb2tlLXdpZHRoPSIzLjUiLz48cGF0aCBkPSJNMjQgM3Y0Mk0zIDI0aDQyIiBzdHJva2U9IiNmZmYiIHN0cm9rZS13aWR0aD0iMy41Ii8%2BPHBhdGggZD0iTTI0IDI0VjNBMjEgMjEgMCAwIDEgNDUgMjRaIiBmaWxsPSIjZmZmIi8%2BPC9zdmc%2B" alt="Live Demo"></a>
<a href="https://grids-and-circles-api.ledraco.dev/swagger-ui.html"><img src="https://img.shields.io/badge/Swagger-6B4A33?style=for-the-badge&logo=swagger&logoColor=white" alt="Swagger"></a>
<a href="docs/README.md"><img src="https://img.shields.io/badge/Docs-B08356?style=for-the-badge&logo=readthedocs&logoColor=white" alt="Docs"></a>
<a href="https://www.figma.com/design/gUEUnOJMoWThIxIrTMcilb"><img src="https://img.shields.io/badge/Figma-D9C2A3?style=for-the-badge&logo=figma&logoColor=1F1B18" alt="Figma"></a>
</p>

</div>

<br>

## 목차

1. [프로젝트 소개](#프로젝트-소개)
2. [주요 기능](#주요-기능)
3. [서비스 화면](#서비스-화면)
4. [기술 스택](#기술-스택)
5. [시스템 아키텍처](#시스템-아키텍처)
6. [ERD](#erd)
7. [실행 방법](#실행-방법)
8. [상세 문서](#상세-문서)
9. [팀원 및 담당 역할](#팀원-및-담당-역할)

<br>

## 프로젝트 소개

Grids & Circles는 온라인으로 커피 원두 패키지를 판매하는 작은 로컬 카페입니다. 전날 오후 2시부터 당일 오후 2시까지 들어온 주문을 모아 처리하고, 같은 고객이 하루에 여러 번 주문해도 하나로 묶어 다음 날 배송합니다.

고객은 회원가입 없이 이메일만으로 주문하고 내역을 조회·수정하며, 관리자는 상품·주문·배송과 매출 통계를 한곳에서 관리합니다.

<br>

## 주요 기능

### 고객

| 기능 | 설명 |
| --- | --- |
| 원두 주문 | 회원가입 없이 이메일·주소·우편번호만으로 주문 |
| 배송 시작일 안내 | 오후 2시 이전 주문은 당일, 이후 주문은 다음 날 배송 시작 |
| 주문 내역 조회 | 이메일로 지난 주문과 배송 상태 확인 |
| 주문 수정·취소 | 오후 2시 집계 전까지 상품·수량·배송지 변경 및 취소 |

### 관리자

| 기능 | 설명 |
| --- | --- |
| 상품 관리 | 원두 등록·수정·삭제 |
| 주문·배송 조회 | 상태·주문일·검색어 필터, 페이지네이션, 주문 상세 |
| 매출 통계 | 일별·월별 매출, 인기 원두 TOP 3 |
| 실시간 알림 | 새 주문 팝업(SSE), Discord 알림 |

### 시스템

| 기능 | 설명 |
| --- | --- |
| 오후 2시 자동 집계 | 매일 오후 2시, 지난 24시간 주문을 배송 단위로 집계 |
| 주문 병합 | 같은 이메일·배송지 주문은 하나의 배송번호로 묶음 |
| 배송 상태 변경 | 집계된 주문은 자동으로 배송 완료 처리 |

> 주문·가격·배송·통계 규칙은 [비즈니스 규칙](docs/business-rules.md) 문서를 참고하세요.

<br>

## 서비스 화면

### 고객

<table>
<tr><th width="50%">원두 선택·주문</th><th width="50%">주문 완료</th></tr>
<tr>
<td><a href="docs/images/screens/customer-01-main.jpg"><img src="docs/images/screens/thumbs/customer-01-main.jpg" alt="원두 선택·주문"></a></td>
<td><a href="docs/images/screens/customer-02-order-complete.png"><img src="docs/images/screens/thumbs/customer-02-order-complete.jpg" alt="주문 완료"></a></td>
</tr>
<tr><th>주문 내역 조회</th><th>주문 수정·취소</th></tr>
<tr>
<td><a href="docs/images/screens/customer-03-order-history.png"><img src="docs/images/screens/thumbs/customer-03-order-history.jpg" alt="주문 내역 조회"></a></td>
<td><a href="docs/images/screens/customer-04-order-edit.jpg"><img src="docs/images/screens/thumbs/customer-04-order-edit.jpg" alt="주문 수정·취소"></a></td>
</tr>
</table>

### 관리자

<table>
<tr><th width="33%">상품 관리</th><th width="33%">주문·배송 조회</th><th width="33%">매출 통계</th></tr>
<tr>
<td><a href="docs/images/screens/admin-01-products.png"><img src="docs/images/screens/thumbs/admin-01-products.jpg" alt="상품 관리"></a></td>
<td><a href="docs/images/screens/admin-04-orders.png"><img src="docs/images/screens/thumbs/admin-04-orders.jpg" alt="주문·배송 조회"></a></td>
<td><a href="docs/images/screens/admin-05-statistics-daily.png"><img src="docs/images/screens/thumbs/admin-05-statistics-daily.jpg" alt="매출 통계"></a></td>
</tr>
<tr><th width="33%">실시간 알림 팝업</th><th width="33%">Discord 알림</th><th width="33%"></th></tr>
<tr>
<td><a href="docs/images/screens/admin-07-order-notification.png"><img src="docs/images/screens/thumbs/admin-07-order-notification.jpg" alt="실시간 알림 팝업"></a></td>
<td><a href="docs/images/screens/admin-08-discord-notification.png"><img src="docs/images/screens/thumbs/admin-08-discord-notification.jpg" alt="Discord 알림"></a></td>
<td></td>
</tr>
</table>

<br>

## 기술 스택

| 분류 | 기술 |
| --- | --- |
| Backend | <img src="https://img.shields.io/badge/Java_21-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java"> <img src="https://img.shields.io/badge/Spring_Boot_4.2-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot"> <img src="https://img.shields.io/badge/Spring_Data_JPA-6DB33F?style=flat-square&logo=spring&logoColor=white" alt="Spring Data JPA"> |
| Database | <img src="https://img.shields.io/badge/MySQL-4479A1?style=flat-square&logo=mysql&logoColor=white" alt="MySQL"> <img src="https://img.shields.io/badge/H2-09476B?style=flat-square&logo=h2database&logoColor=white" alt="H2"> |
| Frontend | <img src="https://img.shields.io/badge/Next.js_16-000000?style=flat-square&logo=nextdotjs&logoColor=white" alt="Next.js"> <img src="https://img.shields.io/badge/React_19-61DAFB?style=flat-square&logo=react&logoColor=black" alt="React"> <img src="https://img.shields.io/badge/TypeScript-3178C6?style=flat-square&logo=typescript&logoColor=white" alt="TypeScript"> <img src="https://img.shields.io/badge/Tailwind_CSS_4-06B6D4?style=flat-square&logo=tailwindcss&logoColor=white" alt="Tailwind CSS"> <img src="https://img.shields.io/badge/shadcn/ui-000000?style=flat-square&logo=shadcnui&logoColor=white" alt="shadcn/ui"> |
| Infra | <img src="https://img.shields.io/badge/Vercel-000000?style=flat-square&logo=vercel&logoColor=white" alt="Vercel"> <img src="https://img.shields.io/badge/Railway-0B0D0E?style=flat-square&logo=railway&logoColor=white" alt="Railway"> <img src="https://img.shields.io/badge/Cloudflare-F38020?style=flat-square&logo=cloudflare&logoColor=white" alt="Cloudflare"> |
| Test & Docs | <img src="https://img.shields.io/badge/JUnit_5-25A162?style=flat-square&logo=junit5&logoColor=white" alt="JUnit 5"> <img src="https://img.shields.io/badge/Mockito-78A641?style=flat-square" alt="Mockito"> <img src="https://img.shields.io/badge/Swagger-85EA2D?style=flat-square&logo=swagger&logoColor=black" alt="Swagger"> |
| CI & Collaboration | <img src="https://img.shields.io/badge/GitHub_Actions-2088FF?style=flat-square&logo=githubactions&logoColor=white" alt="GitHub Actions"> <img src="https://img.shields.io/badge/Husky-42B983?style=flat-square" alt="Husky"> <img src="https://img.shields.io/badge/ESLint-4B32C3?style=flat-square&logo=eslint&logoColor=white" alt="ESLint"> <img src="https://img.shields.io/badge/Prettier-F7B93E?style=flat-square&logo=prettier&logoColor=black" alt="Prettier"> <img src="https://img.shields.io/badge/Jira-0052CC?style=flat-square&logo=jira&logoColor=white" alt="Jira"> <img src="https://img.shields.io/badge/Figma-F24E1E?style=flat-square&logo=figma&logoColor=white" alt="Figma"> |

<br>

## 시스템 아키텍처

<img src="docs/images/architecture.png" alt="Grids & Circles 시스템 아키텍처">

> 배포 구성과 애플리케이션 구조는 [아키텍처 및 ERD](docs/architecture.md#배포-구성) 문서를 참고하세요.

<br>

## ERD

```mermaid
erDiagram
    products ||--o{ order_items : "상품"
    orders ||--|{ order_items : "주문 상세"
    shipments |o--o{ orders : "집계 후 연결"

    products {
        int product_id PK
        varchar(100) name "상품명"
        int price "가격"
        varchar(1000) description "설명"
        varchar(500) image_url "사진"
        boolean is_deleted "삭제 여부"
        datetime created_at
        datetime updated_at
    }

    orders {
        int order_id PK
        int shipment_id FK "배송 (집계 전 NULL)"
        varchar(255) email "이메일"
        varchar(255) address "주소"
        varchar(30) postcode "우편번호"
        int total_price "주문 금액"
        date cutoff_date "집계 기준일"
        varchar(30) status "주문 상태"
        bigint version "낙관적 락"
        datetime created_at
        datetime updated_at
    }

    order_items {
        int order_item_id PK
        int order_id FK
        int product_id FK
        int quantity "수량"
        int unit_price "주문 당시 단가"
        datetime created_at
        datetime updated_at
    }

    shipments {
        int shipment_id PK
        varchar(255) email UK "이메일"
        varchar(255) address UK "주소"
        varchar(30) postcode UK "우편번호"
        date cutoff_date UK "집계 기준일"
        datetime created_at
        datetime updated_at
    }
```

> 테이블 관계와 제약 조건은 [아키텍처 및 ERD](docs/architecture.md#erd-요약) 문서를 참고하세요.

<br>

## 실행 방법

필수: JDK 21, Node.js 24, pnpm 12.21.0, Git

```bash
git clone https://github.com/prgrms-be-devcourse/NBE14-16-1-pork.git
cd NBE14-16-1-pork
pnpm install  # Git 훅(husky·commitlint) 설치
```

각각 별도 터미널에서 실행합니다.

```bash
# Backend (저장소 루트에서)
cd backend
./gradlew bootRun
```

```bash
# Frontend (저장소 루트에서)
cd frontend
pnpm install
test -f .env.local || cp .env.example .env.local
pnpm dev
```

고객: [localhost:3000](http://localhost:3000/) · 관리자: [localhost:3000/admin](http://localhost:3000/admin) · [Swagger UI](http://localhost:8080/swagger-ui.html)

> Windows PowerShell 명령, H2 콘솔 접속, Discord 웹훅 설정, 화면별 경로는 [로컬 실행 가이드](docs/getting-started.md) 문서를 참고하세요.

<br>

## 상세 문서

| 문서 | 내용 |
| --- | --- |
| [아키텍처 및 ERD](docs/architecture.md) | 배포 구성·ERD·프로젝트 구조·기술 스택·알림 구조 |
| [비즈니스 규칙](docs/business-rules.md) | 주문·가격·배송·통계 |
| [API 명세](docs/api-reference.md) | REST API·오류 코드·SSE·Discord |
| [로컬 실행 가이드](docs/getting-started.md) | 설치·실행·환경변수·화면별 경로 |
| [핵심 기술적 성과](docs/technical-highlights.md) | 배송 자동화·정합성·통계·알림·테스트·협업 |
| [테스트와 품질 검증](docs/testing.md) | 테스트 방법·통합 체크리스트·CI |
| [개발 범위 및 협업](docs/project-scope.md) | 목표·구현 범위·역할·협업·후속 범위 |

개발 가이드: [Backend](backend/README.md) · [Frontend](frontend/README.md) · [CONTRIBUTING](.github/CONTRIBUTING.md)

<br>

## 팀원 및 담당 역할

| | <img src="https://github.com/Minse5k.png" width="100" alt="박민석"> | <img src="https://github.com/yewonjune.png" width="100" alt="정예원"> | <img src="https://github.com/LownC.png" width="100" alt="정원석"> | <img src="https://github.com/tbafe26.png" width="100" alt="오세찬"> |
| :---: | :---: | :---: | :---: | :---: |
| | **[박민석](https://github.com/Minse5k)** | **[정예원](https://github.com/yewonjune)** | **[정원석](https://github.com/LownC)** | **[오세찬](https://github.com/tbafe26)** |
| **Backend** | 주문 API<br>Discord 알림 | 상품 API<br>실시간 알림 | 배송 API<br>통계 API | 관리자 주문 API |
| **Frontend** | 고객 주문 화면 | 상품 화면<br>알림 팝업 | 통계 화면 | 관리자 주문 화면<br>고객 화면 UI/UX |
| **기반·협업** | GitHub–Jira 연동 | 백엔드 초기 환경 구성<br>GitHub–Slack 연동 | ERD·API 명세 | 프론트엔드 초기 환경 구성<br>CI/CD 구축<br>배포 인프라 구성 |
