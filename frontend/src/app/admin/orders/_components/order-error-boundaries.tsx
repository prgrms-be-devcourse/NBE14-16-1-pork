'use client';

import { catchError, type ErrorInfo } from 'next/error';

import { Button } from '@/components/ui/button';

function OrderTableErrorFallback(_props: object, { retry }: ErrorInfo) {
	return (
		<div
			role='alert'
			className='flex h-[446px] flex-col items-center justify-center gap-md rounded-lg border border-border-default bg-bg-surface text-center'>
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
		<div
			role='alert'
			className='flex h-[86px] items-center justify-between gap-md rounded-lg border border-border-default bg-bg-surface px-md'>
			<p className='text-body-medium text-text-secondary'>주문 현황을 불러오지 못했습니다.</p>
			<Button type='button' variant='outline' size='sm' onClick={() => retry()}>
				다시 시도
			</Button>
		</div>
	);
}

export const OrderTableErrorBoundary = catchError(OrderTableErrorFallback);
export const OrderStatsErrorBoundary = catchError(OrderStatsErrorFallback);
