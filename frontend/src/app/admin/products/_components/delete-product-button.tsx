'use client';

import { useState, useTransition } from 'react';

import { Button } from '@/components/ui/button';

import { deleteProductAction } from '../actions';

type DeleteProductButtonProps = {
	productId: number;
	name: string;
};

export function DeleteProductButton({ productId, name }: DeleteProductButtonProps) {
	const [isPending, startTransition] = useTransition();
	const [errorMessage, setErrorMessage] = useState<string | null>(null);

	function handleClick() {
		const isConfirmed = window.confirm(
			`'${name}' 상품을 삭제할까요?\n삭제한 상품은 고객 화면에서 사라지고 다시 판매할 수 없습니다.`
		);
		if (!isConfirmed) return;

		setErrorMessage(null);
		startTransition(async () => {
			const result = await deleteProductAction(productId);
			setErrorMessage(result.errorMessage);
		});
	}

	return (
		<>
			<Button
				type='button'
				variant='destructive'
				size='sm'
				aria-label={`${name} 삭제`}
				disabled={isPending}
				onClick={handleClick}>
				{isPending ? '삭제 중' : '삭제'}
			</Button>
			{errorMessage && (
				<p role='alert' className='basis-full text-caption text-text-danger'>
					{errorMessage}
				</p>
			)}
		</>
	);
}
