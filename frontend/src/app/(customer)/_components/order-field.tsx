'use client';

import { useId, useState } from 'react';

import { CUSTOMER_INPUT_CLASS } from './input-class';

type OrderFieldProps = {
	name: 'email' | 'address' | 'postcode';
	label: string;
	placeholder: string;
	maxLength: number;
	// 입력칸을 벗어날 때 형식이 맞지 않으면 보여줄 문구
	invalidMessage: string;
} & Pick<
	React.ComponentProps<'input'>,
	'type' | 'autoComplete' | 'inputMode' | 'pattern' | 'defaultValue'
>;

// 주문서 입력칸. 모두 필수이며, 입력칸을 벗어날 때 브라우저 검사 결과로 오류 문구를 보여준다
export function OrderField({ name, label, invalidMessage, ...inputProps }: OrderFieldProps) {
	const id = useId();
	const [error, setError] = useState<string | null>(null);
	const isInvalid = error !== null;

	function messageFor(input: HTMLInputElement) {
		if (input.validity.valid) return null;
		return input.validity.valueMissing ? '필수 입력 항목이에요' : invalidMessage;
	}

	// 입력칸을 벗어날 때는 빈칸을 오류로 보지 않는다(아직 입력하지 않았을 수 있다)
	function validate(input: HTMLInputElement) {
		setError(input.value === '' ? null : messageFor(input));
	}

	return (
		<div className='flex flex-col gap-1.5'>
			<label htmlFor={id} className='text-body-medium-strong'>
				{label}
				<span aria-hidden='true' className='ml-0.5 text-text-danger'>
					*
				</span>
			</label>
			<input
				id={id}
				name={name}
				required
				aria-invalid={isInvalid}
				aria-describedby={isInvalid ? `${id}-error` : undefined}
				className={CUSTOMER_INPUT_CLASS}
				onBlur={(event) => validate(event.currentTarget)}
				onChange={(event) => isInvalid && validate(event.currentTarget)}
				onInvalid={(event) => {
					event.preventDefault();
					setError(messageFor(event.currentTarget));
				}}
				{...inputProps}
			/>
			{isInvalid && (
				<p id={`${id}-error`} className='text-caption text-text-danger'>
					{error}
				</p>
			)}
		</div>
	);
}
