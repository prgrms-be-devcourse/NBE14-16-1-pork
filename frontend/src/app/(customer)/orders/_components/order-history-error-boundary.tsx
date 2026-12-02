'use client';

import { catchError, type ErrorInfo } from 'next/error';

import { Button } from '@/components/ui/button';

function OrderHistoryErrorFallback(_props: object, { retry }: ErrorInfo) {
	return (
		<div role='alert' className='flex flex-col items-center gap-md py-3xl text-center'>
			<p className='text-body-medium text-text-secondary'>
				주문 내역을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.
			</p>
			<Button type='button' variant='outline' onClick={() => retry()}>
				다시 시도
			</Button>
		</div>
	);
}

export const OrderHistoryErrorBoundary = catchError(OrderHistoryErrorFallback);
