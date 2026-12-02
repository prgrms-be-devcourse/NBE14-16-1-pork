// 고객 화면 입력칸 공통 모양: 평소에는 옅은 테두리, 마우스를 올리면 조금 진하게, 입력 중에는 진한 테두리와 옅은 그림자
// 서버 컴포넌트(주문 내역 조회)에서도 쓰므로 'use client' 파일과 분리한다
export const CUSTOMER_INPUT_CLASS =
	'h-(--size-control-field) w-full rounded-md border border-border-default bg-bg-surface px-sm text-body-medium outline-none transition-[border-color,box-shadow] placeholder:text-text-placeholder hover:border-text-placeholder focus-visible:border-border-strong focus-visible:ring-3 focus-visible:ring-bg-inverse/10 aria-invalid:border-border-danger aria-invalid:focus-visible:ring-border-danger/15';
