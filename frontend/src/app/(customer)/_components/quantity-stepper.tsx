'use client';

import { MinusIcon, PlusIcon } from 'lucide-react';

import { Button } from '@/components/ui/button';

const MAX_QUANTITY = 99;

type QuantityStepperProps = {
	value: number;
	onChange: (value: number) => void;
	// 스크린리더에 "○○ 수량"처럼 어떤 상품의 수량인지 알려준다
	label: string;
	// 주문 패널은 0개(담지 않음)부터 시작한다
	min?: number;
	// 판매가 끝난 원두는 처음 주문한 수량까지만 담을 수 있다
	max?: number;
};

export function QuantityStepper({
	value,
	onChange,
	label,
	min = 1,
	max = MAX_QUANTITY,
}: QuantityStepperProps) {
	return (
		<div
			role='group'
			aria-label={`${label} 수량`}
			className='inline-flex items-center rounded-full border border-border-subtle bg-bg-surface'>
			<Button
				type='button'
				variant='ghost'
				size='icon-sm'
				className='h-8 w-(--size-control-sm) rounded-full'
				aria-label={`${label} 하나 빼기`}
				disabled={value <= min}
				onClick={() => onChange(value - 1)}>
				<MinusIcon />
			</Button>
			<output aria-live='polite' className='w-xl text-center text-body-medium-strong tabular-nums'>
				{value}
			</output>
			<Button
				type='button'
				variant='ghost'
				size='icon-sm'
				className='h-8 w-(--size-control-sm) rounded-full'
				aria-label={`${label} 하나 더하기`}
				disabled={value >= max}
				onClick={() => onChange(value + 1)}>
				<PlusIcon />
			</Button>
		</div>
	);
}
