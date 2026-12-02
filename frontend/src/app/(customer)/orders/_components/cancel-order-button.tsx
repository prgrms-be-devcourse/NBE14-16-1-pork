'use client';

import { useState, useTransition } from 'react';

import { Button } from '@/components/ui/button';

import { cancelOrderAction } from '../actions';

export function CancelOrderButton({ orderId }: { orderId: number }) {
	const [isPending, startTransition] = useTransition();
	const [errorMessage, setErrorMessage] = useState<string | null>(null);

	function handleClick() {
		const isConfirmed = window.confirm(
			`주문 #${orderId}을 취소할까요?\n취소한 주문은 다시 되돌릴 수 없습니다.`
		);
		if (!isConfirmed) return;

		setErrorMessage(null);
		startTransition(async () => {
			const result = await cancelOrderAction(orderId);
			setErrorMessage(result.errorMessage);
		});
	}

	return (
		<div className='flex flex-col items-end gap-2xs'>
			<Button
				type='button'
				variant='outline'
				size='sm'
				aria-label={`주문 #${orderId} 취소`}
				disabled={isPending}
				onClick={handleClick}>
				{isPending ? '취소 중' : '주문 취소'}
			</Button>
			{errorMessage && (
				<p role='alert' className='text-caption text-text-danger'>
					{errorMessage}
				</p>
			)}
		</div>
	);
}
