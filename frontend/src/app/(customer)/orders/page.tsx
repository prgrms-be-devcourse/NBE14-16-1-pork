import { Suspense } from 'react';
import Link from 'next/link';

import { Button } from '@/components/ui/button';
import { APIError } from '@/lib/api';
import { formatDate, formatKoreanMonthDayTime, formatKoreanTime, formatPrice } from '@/lib/format';
import { formatMonthDayWeekday } from '@/lib/kst-date';
import { getOrders, type OrderHistory, type OrderStatus } from '@/lib/orders';
import { cn } from '@/lib/utils';

import { CUSTOMER_INPUT_CLASS } from '../_components/input-class';
import { CancelOrderButton } from './_components/cancel-order-button';
import { OrderHistoryErrorBoundary } from './_components/order-history-error-boundary';

const INVALID_EMAIL_CODE = 40002;

// 상태는 버튼과 헷갈리지 않게 테두리만 있는 뱃지로 쓰고, 진하기로 지금 진행 중인 주문을 구분한다
const STATUS_BADGE: Record<OrderStatus, { label: string; className: string }> = {
	PENDING: { label: '주문 접수', className: 'border-border-strong text-text-primary' },
	CONFIRMED: { label: '배송 시작', className: 'border-border-default text-text-secondary' },
	CANCELED: { label: '주문 취소', className: 'border-border-default text-text-placeholder' },
};

export default function OrderHistoryPage({ searchParams }: PageProps<'/orders'>) {
	return (
		<div className='mx-auto flex w-full max-w-210 flex-col gap-lg px-md py-2xl lg:px-xl lg:py-4xl'>
			<div className='flex flex-col gap-2xs'>
				<h1 className='text-heading-h2'>주문 내역 조회</h1>
				{/* 수정·취소 규칙은 주문마다 반복하지 않고 여기서 한 번만 알려준다 */}
				<p className='text-body-large text-text-secondary'>
					오후 2시 전 주문은 그날 오후 2시까지 수정하거나 취소할 수 있어요.
				</p>
			</div>
			<Suspense fallback={<EmailForm email='' />}>
				{searchParams.then(({ email }) => (
					<OrderSearch email={typeof email === 'string' ? email.trim() : ''} />
				))}
			</Suspense>
		</div>
	);
}

function OrderSearch({ email }: { email: string }) {
	return (
		<>
			<EmailForm email={email} />
			{email && (
				<OrderHistoryErrorBoundary key={email}>
					<Suspense fallback={<OrderHistorySkeleton />}>
						<OrderHistoryList email={email} />
					</Suspense>
				</OrderHistoryErrorBoundary>
			)}
		</>
	);
}

function EmailForm({ email }: { email: string }) {
	return (
		<form
			action='/orders'
			className='flex items-end gap-sm rounded-xl border border-border-subtle bg-bg-surface p-lg'>
			<label className='flex flex-1 flex-col gap-1.5'>
				<span className='text-body-medium-strong'>주문할 때 입력한 이메일</span>
				<input
					name='email'
					type='email'
					required
					autoComplete='email'
					defaultValue={email}
					placeholder='예: kim@example.com'
					className={CUSTOMER_INPUT_CLASS}
				/>
			</label>
			<Button type='submit' className='h-(--size-control-field) rounded-full px-lg'>
				조회
			</Button>
		</form>
	);
}

async function OrderHistoryList({ email }: { email: string }) {
	const result = await findOrders(email);
	if ('errorMessage' in result) {
		return (
			<p role='alert' className='text-body-small text-text-danger'>
				{result.errorMessage}
			</p>
		);
	}
	if (result.orders.length === 0) {
		return (
			<p className='rounded-xl border border-border-subtle bg-bg-surface p-xl text-center text-body-medium text-text-secondary'>
				이 이메일로 들어온 주문이 없어요.
			</p>
		);
	}

	// 같은 날 주문은 날짜 머리글 하나 아래로 묶는다(받은 순서 그대로, 최신 날짜가 위)
	const groups = Map.groupBy(result.orders, (order) => formatDate(order.createdAt));

	return (
		<div className='flex flex-col gap-2xl'>
			{[...groups].map(([date, orders]) => (
				<section key={date} aria-labelledby={`orders-${date}`} className='flex flex-col gap-sm'>
					<h2 id={`orders-${date}`} className='text-heading-h4'>
						{formatMonthDayWeekday(date)}
					</h2>
					<ul className='flex flex-col gap-md'>
						{orders.map((order) => (
							<OrderCard key={order.orderId} order={order} />
						))}
					</ul>
				</section>
			))}
		</div>
	);
}

async function findOrders(email: string) {
	try {
		return { orders: await getOrders(email) };
	} catch (error) {
		if (error instanceof APIError && error.code === INVALID_EMAIL_CODE) {
			return { errorMessage: '이메일 형식을 확인해 주세요.' };
		}
		throw error;
	}
}

// 주문번호 대신 원두와 주문 시각으로 주문을 알아보게 한다. 정보 표기는 주문 완료 화면과 같은 "항목  값" 형식
function OrderCard({ order }: { order: OrderHistory }) {
	const badge = STATUS_BADGE[order.status];
	const title =
		order.otherItemCount > 0
			? `${order.representativeProductName} 외 ${order.otherItemCount}종`
			: order.representativeProductName;
	// 확인 창과 스크린리더에는 날짜까지 넣어 어떤 주문인지 알 수 있게 한다
	const orderLabel = `${formatKoreanMonthDayTime(order.createdAt)} ${title}`;

	return (
		<li className='flex flex-col gap-md rounded-xl border border-border-subtle bg-bg-surface p-xl'>
			{/* 상태를 가장 먼저 읽히게 상품명 앞에 두고, 상품명이 길어 넘어가도 뱃지는 첫 줄에 고정한다 */}
			<div className='flex items-start gap-xs'>
				<span
					className={cn(
						'mt-px shrink-0 rounded-full border px-2.5 py-0.5 text-label-badge',
						badge.className
					)}>
					{badge.label}
				</span>
				<h3 className='min-w-0 text-heading-h4'>{title}</h3>
			</div>
			<dl className='grid grid-cols-[64px_1fr] gap-x-sm gap-y-2xs text-body-small'>
				<dt className='text-text-secondary'>주문시각</dt>
				<dd>{formatKoreanTime(order.createdAt)}</dd>
				<dt className='text-text-secondary'>배송지</dt>
				<dd>{order.address}</dd>
			</dl>
			<div className='flex flex-wrap items-center justify-between gap-sm border-t border-divider pt-md'>
				<p className='flex min-h-(--size-control-sm) items-center text-heading-h3 tabular-nums'>
					{formatPrice(order.totalPrice)}
				</p>
				{order.status === 'PENDING' && (
					<div className='flex items-center gap-2xs'>
						{/* 계속 진행하는 동작(수정)은 굵게, 되돌릴 수 없는 동작(취소)은 한 단계 낮춰 둔다 */}
						<Button asChild variant='ghost' size='sm' className='rounded-full px-md font-bold'>
							<Link href={`/orders/${order.orderId}/edit`} aria-label={`${orderLabel} 주문 수정`}>
								주문 수정
							</Link>
						</Button>
						<CancelOrderButton orderId={order.orderId} orderLabel={orderLabel} />
					</div>
				)}
			</div>
		</li>
	);
}

// 불러온 뒤 화면이 밀리지 않도록 실제 목록과 같은 구조·글자 크기로 자리를 잡아 둔다.
// 글자는 투명하게 두고 배경만 칠해, 줄 높이가 실제 문구와 똑같이 잡히게 한다
function OrderHistorySkeleton() {
	const bone = 'rounded-sm bg-bg-placeholder text-transparent';
	return (
		<section aria-busy='true' aria-label='주문 내역을 불러오는 중' className='flex flex-col gap-sm'>
			<p aria-hidden className='text-heading-h4'>
				<span className={bone}>12월 1일(화)</span>
			</p>
			<ul aria-hidden className='flex flex-col gap-md'>
				{Array.from({ length: 2 }, (_, index) => (
					<li
						key={index}
						className='flex flex-col gap-md rounded-xl border border-border-subtle bg-bg-surface p-xl'>
						<div className='flex items-start gap-xs'>
							<span
								className={cn(
									bone,
									'mt-px rounded-full border border-transparent px-2.5 py-0.5 text-label-badge'
								)}>
								주문 접수
							</span>
							<span className={cn(bone, 'text-heading-h4')}>Columbia Nariño 외 1종</span>
						</div>
						<div className='grid grid-cols-[64px_1fr] gap-x-sm gap-y-2xs text-body-small'>
							<span className={cn(bone, 'justify-self-start')}>주문시각</span>
							<span className={cn(bone, 'justify-self-start')}>오후 2시 38분</span>
							<span className={cn(bone, 'justify-self-start')}>배송지</span>
							<span className={cn(bone, 'justify-self-start')}>서울시 마포구 월드컵로 14</span>
						</div>
						{/* 수정·취소 버튼(작은 버튼 높이)이 있는 줄과 높이를 맞춘다 */}
						<div className='flex items-center justify-between border-t border-divider pt-md'>
							<span className={cn(bone, 'text-heading-h3')}>16,000원</span>
							<span className='h-(--size-control-sm)' />
						</div>
					</li>
				))}
			</ul>
		</section>
	);
}
