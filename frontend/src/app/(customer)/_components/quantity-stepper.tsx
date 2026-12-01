'use client';

import { MinusIcon, PlusIcon } from 'lucide-react';

import { Button } from '@/components/ui/button';

const MIN_QUANTITY = 1;
const MAX_QUANTITY = 99;

type QuantityStepperProps = {
	value: number;
	onChange: (value: number) => void;
	// 스크린리더에 "○○ 수량"처럼 어떤 상품의 수량인지 알려준다
	label: string;
};

export function QuantityStepper({ value, onChange, label }: QuantityStepperProps) {
	return (
		<div
			role='group'
			aria-label={`${label} 수량`}
			className='inline-flex items-center rounded-md border border-border-default bg-bg-surface'>
			<Button
				type='button'
				variant='ghost'
				size='icon-sm'
				aria-label='수량 줄이기'
				disabled={value <= MIN_QUANTITY}
				onClick={() => onChange(value - 1)}>
				<MinusIcon />
			</Button>
			<output aria-live='polite' className='w-xl text-center text-body-small tabular-nums'>
				{value}
			</output>
			<Button
				type='button'
				variant='ghost'
				size='icon-sm'
				aria-label='수량 늘리기'
				disabled={value >= MAX_QUANTITY}
				onClick={() => onChange(value + 1)}>
				<PlusIcon />
			</Button>
		</div>
	);
}
