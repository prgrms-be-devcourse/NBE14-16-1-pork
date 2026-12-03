# Grids & Circles 상세 기술 문서

[← 프로젝트 README](../README.md)

| 문서 | 내용 |
| --- | --- |
| [시스템 아키텍처 및 ERD](architecture.md) | 배포 구성, 애플리케이션 구조, ERD, 프로젝트 구조, 기술 스택, 알림 구조 |
| [핵심 비즈니스 규칙](business-rules.md) | 마감·병합·가격·주문 수정·취소·통계·정합성 |
| [API 명세 및 알림 이벤트](api-reference.md) | REST API, 오류 코드, 매출·인기 상품 예시, SSE·Discord |
| [로컬 실행 및 배포 확인 가이드](getting-started.md) | 설치, 실행, Windows/macOS/Linux, 환경변수, 화면별 경로 |
| [핵심 기술적 성과](technical-highlights.md) | 배송 자동화, 데이터 정합성, 운영 통계, 이벤트 알림, 테스트와 협업 |
| [테스트와 품질 검증](testing.md) | 실행 명령, 테스트 영역, 통합 확인 목록, CI |
| [개발 범위 및 협업](project-scope.md) | 목표, 구현 범위, 역할, 협업, 후속 범위 |

기존 개발 가이드: [Backend](../backend/README.md) · [Frontend](../frontend/README.md) · [팀 협업 규칙](../.github/CONTRIBUTING.md).

실제 API 계약과 설정은 Controller·DTO·설정 파일을 기준으로 합니다. 이 문서는 학습용 프로젝트의 기술 세부 사항을 정리합니다.
