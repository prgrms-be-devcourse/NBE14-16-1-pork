# 테스트와 품질 검증

[← 프로젝트 README](../README.md) · [문서 목차](README.md)

> 기준: 2026-12-02, [main 스냅샷 `a280ceb`](https://github.com/prgrms-be-devcourse/NBE14-16-1-pork/commit/a280ceb403fe086a6c95763ddf5ac52a6804b3dc). 코드와 설정 기준이며 배포 상태와는 구분합니다.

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

테스트 프로파일은 [application-test.yml](../backend/src/test/resources/application-test.yml)의 인메모리 H2(ddl-auto: create-drop)를 사용합니다. 테스트 프로파일에서는 배송 스케줄링 및 초기 상품 등록을 비활성화하여 DB와 실행 시간에 의존하지 않는 검증을 지원합니다. 테스트에서 스케줄러의 집계 메서드를 직접 호출하는 것은 가능합니다.

| 테스트 영역 | 주요 검증 |
| --- | --- |
| 상품 | CRUD, 논리 삭제, 가격·이미지 주소 검증, 공통 예외 응답 |
| 주문 | 수량·이메일·우편번호 검증, 주문 당시 단가 보존, 주문 생성·상세 조회, 마감 전 수정·취소, 수정·취소와 배송 집계 동시 변경 충돌 |
| 배송 | 13:59:59 / 14:00:00 경계, 마감일 계산, 그룹 병합, 누락 주문 복구, 날짜별 실패 격리, 중복 집계 방지, 목록·상세 조회 |
| 관리자 주문 | 페이징·정렬, 검색·상태·기간 필터, 중복 주문 방지 및 예외 응답 |
| 관리자 매출 통계 (PORK-41) | 날짜 범위 경계, 취소 주문 제외, Long 집계, 중복 집계 방지, 일별·월별 보정, 평균 주문 금액, 기간·형식 검증, MockMvc 공통 응답 및 CORS |
| 인기 원두 통계 (PORK-42) | 판매량 합산, TOP 3 제한, 동률 정렬, 취소 제외, 논리 삭제 이력, Long 판매량, 공통 날짜 검증, 빈 배열, Swagger 및 CORS |
| 날짜·시간 공통 처리 | KST 직렬화·역직렬화, 잘못된 날짜 거부 |
| SSE 알림 | 생성·수정·취소 커밋 후 전송, 롤백 시 미전송, 배송 집계 이벤트 변환 |
| Discord 알림 | 웹훅 JSON·오류·주소 미설정, 커밋 후 전송, 롤백 시 미전송, 실패해도 주문 저장, 카드 종류별 제목·내용·색 |

Gradle 테스트 결과는 backend/build/reports/tests/test/index.html에서 확인할 수 있고, Checkstyle 결과는 backend/build/reports/checkstyle/main.html에서 확인할 수 있습니다.

### Frontend

frontend 디렉터리에서 실행합니다.

```bash
pnpm format:check
pnpm lint
pnpm typecheck
pnpm build
```

[Frontend CI](../.github/workflows/frontend-ci.yml)는 frontend 관련 변경 또는 해당 워크플로 변경이 포함된 main 대상 PR 및 main push에서 위 검사를 실행합니다. [Backend CI](../.github/workflows/backend-ci.yml)는 backend 관련 변경 또는 해당 워크플로 변경이 포함된 main 대상 PR 및 main push에서 Gradle 빌드, Checkstyle 및 테스트를 실행합니다.

API 실서버 연동은 Swagger UI 또는 HTTP 클라이언트를 활용해 확인합니다. 기존 로컬 DB 및 운영 데이터와 별도의 테스트 환경에서 검증합니다.

## 고객 UI 및 관리자 기능 통합 체크리스트 (실행 권장)

다음은 제출 전 확인할 시나리오이며, 이 문서 작성 과정에서 새로 실행한 테스트 결과가 아닙니다.

- [ ] 빈 장바구니 제출 차단, 주문 완료 화면의 집계일과 주문 금액, 새로고침 후 장바구니 유지.
- [ ] 모바일 375px 화면에서 주문 창 열기·닫기, 입력 유효성 검사, 키보드 포커스 및 스크롤 동작.
- [ ] 주문 내역 날짜별 그룹, 상태 배지, 취소 확인 모달 및 주문 유지 버튼.
- [ ] 수량 유지·감소 시 기존 단가 보존, 증가 시 전체 수량에 현재 단가 적용, 판매 종료 상품 수량 증가 제한.
- [ ] 같은 이메일·배송지·집계일 주문 병합, 다른 주소 분리, 취소 주문 제외. 마감 이전·정각·이후 케이스.
- [ ] 스케줄러 재실행·누락 복구·중복 방지, 주문 수정·취소와 집계 동시 변경 시 정합성.
- [ ] 관리자 주문 키워드·상태·기간 검색, 페이지 전환, 집계 후 동일 그룹의 배송번호 일치.
- [ ] 배송 목록·상세 API에서 연결 주문과 상품별 합산 수량 확인.
- [ ] 매출·인기 원두 통계 조회 조건 변경 즉시 반영, 일별·월별, 0건·동률·취소 주문 사례.
- [ ] SSE 주문 3종 및 배송 집계 팝업, 연결 중단·복구 및 수동 재연결.
- [ ] 테스트용 Discord 채널의 웹훅 알림 4종 확인. 웹훅이 없을 때도 주문 처리가 되는지 확인.

## 검증 기준과 실행 결과 구분

현재 문서는 기존 테스트 설명 및 확인된 테스트 소스를 정리한 것입니다. 테스트 통과 건수, 배포 환경의 상태 또는 성능 수치를 새로 측정하지 않았습니다. 최신 실행 결과는 저장소의 Actions에서 확인하세요.

- [PORK-52 최종 Frontend CI](https://github.com/prgrms-be-devcourse/NBE14-16-1-pork/actions/runs/46817357200): 병합 전 최종 커밋 f9908b1 기준 성공.
- 백엔드·전체 통합 테스트는 변경 적용 후 별도 실행 기록으로 확인합니다.
