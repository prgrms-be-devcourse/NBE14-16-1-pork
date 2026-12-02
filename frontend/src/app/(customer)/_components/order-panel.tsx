'use client';

import { useEffect, useId, useRef, useState } from 'react';
import { InfoIcon, XIcon } from 'lucide-react';

import { Button } from '@/components/ui/button';
import { formatPrice } from '@/lib/format';
import { cn } from '@/lib/utils';

type OrderPanelProps = {
	title: string;
	count: number;
	totalPrice: number;
	// 모바일 하단 바의 버튼 문구
	openLabel: string;
	// 원두 목록. 데스크톱에서는 원두가 많아지면 이 칸만 스크롤된다
	items: React.ReactNode;
	// 입력칸. 모바일 창에서는 원두 목록과 함께 스크롤된다
	children: React.ReactNode;
	// 안내, 합계, 주문 버튼. 모바일 창 아래에 붙어 있는다
	footer: React.ReactNode;
};

// 데스크톱은 오른쪽에 펼쳐 두고, 모바일은 하단 바를 눌러 아래에서 올라오는 창으로 연다
// 같은 요소를 위치만 바꿔 쓰므로 입력하던 값이 창을 닫았다 열어도 남는다
export function OrderPanel({
	title,
	count,
	totalPrice,
	openLabel,
	items,
	children,
	footer,
}: OrderPanelProps) {
	const titleId = useId();
	const [isOpen, setIsOpen] = useState(false);
	const closeRef = useRef<HTMLButtonElement>(null);
	const openRef = useRef<HTMLButtonElement>(null);

	useEffect(() => {
		if (!isOpen) return;
		closeRef.current?.focus();
		function handleKeyDown(event: KeyboardEvent) {
			if (event.key !== 'Escape') return;
			setIsOpen(false);
			openRef.current?.focus();
		}
		window.addEventListener('keydown', handleKeyDown);
		return () => window.removeEventListener('keydown', handleKeyDown);
	}, [isOpen]);

	function close() {
		setIsOpen(false);
		openRef.current?.focus();
	}

	return (
		<>
			<aside
				aria-labelledby={titleId}
				role={isOpen ? 'dialog' : undefined}
				aria-modal={isOpen || undefined}
				// 데스크톱(화면 높이 충분): 상품 목록을 내려도 헤더(80px) 아래에 붙어 있고, 높이는 화면 안에 맞춘다
				// 화면이 낮으면 패널을 펼친 채 페이지와 함께 스크롤해, 스크롤바가 겹치지 않게 한다
				className={cn(
					'flex-col rounded-xl border border-border-subtle bg-bg-surface panel-fit:sticky panel-fit:top-[calc(80px+var(--spacing-md))] panel-fit:max-h-[calc(100dvh-80px-var(--spacing-md)*2)]',
					isOpen
						? 'fixed inset-x-0 bottom-0 z-40 flex max-h-[90dvh] rounded-b-none border-0 lg:rounded-b-xl lg:border'
						: 'hidden lg:flex'
				)}>
				<div className='flex items-center justify-between px-xl pt-xl'>
					<h2 id={titleId} className='text-heading-h3'>
						{title}
					</h2>
					<Button
						ref={closeRef}
						type='button'
						variant='ghost'
						size='icon'
						className='-my-sm -mr-sm rounded-full lg:hidden'
						aria-label='주문 창 닫기'
						onClick={close}>
						<XIcon />
					</Button>
				</div>
				{/* 모바일 창: 원두 목록과 입력칸을 함께 스크롤한다(키보드가 올라와도 입력칸이 가려지지 않게).
				    데스크톱: 입력칸·합계·버튼은 자리를 지키고, 남는 높이 안에서 원두 목록만 스크롤한다(스크롤바는 페이지와 원두 목록 두 개뿐) */}
				<div className='scrollbar-line min-h-0 flex-1 overflow-y-auto overscroll-contain lg:overflow-visible panel-fit:flex panel-fit:flex-col'>
					{/* 스크롤 칸은 패널 폭 전체로 잡아 스크롤바가 패널 오른쪽 끝에 붙게 한다 */}
					<div className='scrollbar-line px-xl py-xs panel-fit:min-h-36 panel-fit:flex-1 panel-fit:overflow-y-auto panel-fit:overscroll-contain'>
						{items}
					</div>
					<div className='mx-xl shrink-0 border-t border-divider' />
					<div className='shrink-0'>{children}</div>
				</div>
				<div className='flex flex-col gap-md px-xl pt-lg pb-[calc(24px+env(safe-area-inset-bottom))] lg:pb-xl'>
					{footer}
				</div>
			</aside>

			{isOpen && (
				<div
					aria-hidden='true'
					className='fixed inset-0 z-30 bg-bg-inverse/45 lg:hidden'
					onClick={close}
				/>
			)}
			<div
				data-order-bar
				className='fixed inset-x-0 bottom-0 z-20 flex items-center justify-between gap-sm bg-bg-inverse px-md pt-sm pb-[calc(12px+env(safe-area-inset-bottom))] text-text-inverse lg:hidden'>
				<p aria-live='polite' className='text-body-medium'>
					{count > 0 ? (
						<>
							원두 {count}개{' '}
							<strong className='ml-xs tabular-nums'>{formatPrice(totalPrice)}</strong>
						</>
					) : (
						'원두를 골라 주문해 보세요'
					)}
				</p>
				<Button
					ref={openRef}
					type='button'
					variant='outline'
					className='shrink-0 rounded-full border-transparent font-bold'
					onClick={() => setIsOpen(true)}>
					{openLabel}
				</Button>
			</div>
		</>
	);
}

// 주문 패널 안 칸: 위 칸과 구분선으로 나누되, 구분선은 패널 안쪽 여백 안에서 긋는다
export function OrderPanelSection({
	children,
	className,
}: {
	children: React.ReactNode;
	className?: string;
}) {
	return <div className={cn('mx-xl border-b border-divider py-lg', className)}>{children}</div>;
}

export function ShippingNotice({ children }: { children: React.ReactNode }) {
	return (
		<p className='grid grid-cols-[16px_1fr] items-start gap-xs rounded-lg bg-bg-muted p-sm text-body-small text-text-subtle'>
			<InfoIcon aria-hidden='true' className='mt-0.5 size-4' />
			<span>{children}</span>
		</p>
	);
}

export function OrderTotal({
	count,
	totalPrice,
	label,
}: {
	count: number;
	totalPrice: number;
	label?: string;
}) {
	return (
		<p aria-live='polite' aria-atomic='true' className='flex items-baseline justify-between'>
			<span className='text-body-large'>{label ?? (count > 0 ? `총 ${count}개` : '합계')}</span>
			<span className='text-heading-h2 tabular-nums'>{formatPrice(totalPrice)}</span>
		</p>
	);
}
