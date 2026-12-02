import { Suspense } from 'react';
import Link from 'next/link';

import { Button } from '@/components/ui/button';
import { APIError } from '@/lib/api';
import { formatKoreanMonthDayTime, formatPrice } from '@/lib/format';
import { getOrders, type OrderHistory, type OrderStatus } from '@/lib/orders';
import { cn } from '@/lib/utils';

import { CancelOrderButton } from './_components/cancel-order-button';
import { OrderHistoryErrorBoundary } from './_components/order-history-error-boundary';

const INVALID_EMAIL_CODE = 40002;

const STATUS_BADGE: Record<OrderStatus, { label: string; className: string }> = {
	PENDING: { label: '주문 접수', className: 'bg-bg-inverse text-text-inverse' },
	CONFIRMED: { label: '배송 준비', className: 'bg-bg-muted text-text-primary' },
	CANCELED: { label: '주문 취소', className: 'border border-border-strong text-text-secondary' },
};

export default function OrderHistoryPage({ searchParams }: PageProps<'/orders'>) {
	return (
		<div className='mx-auto flex w-full max-w-210 flex-col gap-lg'>
			<h1 className='text-heading-h2'>주문 내역 조회</h1>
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
					<Suspense
						fallback={
							<p className='text-center text-body-medium text-text-secondary'>
								주문 내역을 불러오는 중…
							</p>
						}>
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
			className='flex items-end gap-sm rounded-lg border border-border-default bg-bg-surface p-lg'>
			<label className='flex flex-1 flex-col gap-1.5'>
				<span className='text-body-medium'>주문할 때 입력한 이메일</span>
				<input
					name='email'
					type='email'
					required
					autoComplete='email'
					defaultValue={email}
					placeholder='example@email.com'
					className='h-(--size-control-md) rounded-md border border-border-default bg-bg-surface px-sm text-body-medium outline-none placeholder:text-text-placeholder focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50'
				/>
			</label>
			<Button type='submit'>조회</Button>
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
			<p className='rounded-lg border border-border-default bg-bg-surface p-xl text-center text-body-medium text-text-secondary'>
				이 이메일로 접수된 주문이 없습니다.
			</p>
		);
	}

	return (
		<>
			<p className='flex flex-wrap gap-x-md gap-y-2xs text-body-small text-text-secondary'>
				<span>주문 접수 — 오후 2시 집계 전</span>
				<span>배송 준비 — 집계 완료 · 변경 불가</span>
				<span>주문 취소 — 취소된 주문</span>
			</p>
			<ul className='flex flex-col gap-md'>
				{result.orders.map((order) => (
					<OrderCard key={order.orderId} order={order} />
				))}
			</ul>
		</>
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

function OrderCard({ order }: { order: OrderHistory }) {
	const badge = STATUS_BADGE[order.status];
	const title =
		order.otherItemCount > 0
			? `${order.representativeProductName} 외 ${order.otherItemCount}건`
			: `${order.representativeProductName} 1건`;

	return (
		<li className='flex flex-col gap-sm rounded-lg border border-border-default bg-bg-surface p-lg'>
			<div className='flex items-start justify-between gap-md'>
				<div className='flex min-w-0 flex-col gap-2xs'>
					<p className='text-body-small text-text-secondary'>
						{formatKoreanMonthDayTime(order.createdAt)} · 주문번호 #{order.orderId}
					</p>
					<p className='text-heading-h4'>{title}</p>
					<p className='text-body-small text-text-secondary'>{order.address}</p>
				</div>
				<span
					className={cn('shrink-0 rounded-full px-2.5 py-0.5 text-label-badge', badge.className)}>
					{badge.label}
				</span>
			</div>
			<div className='flex items-start justify-between gap-md border-t border-divider pt-sm'>
				<p className='text-heading-h3 tabular-nums'>{formatPrice(order.totalPrice)}</p>
				{order.status === 'PENDING' && (
					<div className='flex items-start gap-xs'>
						<Button asChild variant='outline' size='sm'>
							<Link
								href={`/orders/${order.orderId}/edit`}
								aria-label={`주문 #${order.orderId} 수정`}>
								주문 수정
							</Link>
						</Button>
						<CancelOrderButton orderId={order.orderId} />
					</div>
				)}
			</div>
		</li>
	);
}
