'use client';

import { catchError, type ErrorInfo } from 'next/error';

import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';

import { STAT_CARD_CLASS, TABLE_FRAME_HEIGHT_CLASS, TABLE_FRAME_STYLE } from './order-layout';

import { OrderDetailHeader } from './order-detail-header';

function OrderTableErrorFallback(_props: object, { retry }: ErrorInfo) {
	return (
		<div
			role='alert'
			style={TABLE_FRAME_STYLE}
			className={cn(
				'flex flex-col items-center justify-center gap-md rounded-lg border border-border-default bg-bg-surface text-center',
				TABLE_FRAME_HEIGHT_CLASS
			)}>
			<p className='text-body-medium text-text-secondary'>
				주문 목록을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.
			</p>
			<Button type='button' variant='outline' onClick={() => retry()}>
				다시 시도
			</Button>
		</div>
	);
}

function OrderStatsErrorFallback(_props: object, { retry }: ErrorInfo) {
	return (
		<div role='alert' className={STAT_CARD_CLASS}>
			<p className='text-body-small text-text-secondary'>주문 현황</p>
			<div className='flex min-h-8 items-center justify-between gap-md'>
				<p className='text-body-medium'>불러오지 못했습니다.</p>
				<Button type='button' variant='outline' size='sm' onClick={() => retry()}>
					다시 시도
				</Button>
			</div>
		</div>
	);
}

function OrderDetailErrorFallback({ orderId }: { orderId: number }, { retry }: ErrorInfo) {
	return (
		<>
			<OrderDetailHeader orderId={orderId} />
			<div role='alert' className='flex flex-col items-center gap-md px-xl py-2xl text-center'>
				<p className='text-body-medium text-text-secondary'>주문 상세를 불러오지 못했습니다.</p>
				<Button type='button' variant='outline' onClick={() => retry()}>
					다시 시도
				</Button>
			</div>
		</>
	);
}

export const OrderTableErrorBoundary = catchError(OrderTableErrorFallback);
export const OrderDetailErrorBoundary = catchError(OrderDetailErrorFallback);
export const OrderStatsErrorBoundary = catchError(OrderStatsErrorFallback);
