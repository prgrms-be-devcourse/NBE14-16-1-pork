'use client';

import { useRef, useState, useTransition } from 'react';
import { useRouter } from 'next/navigation';
import { XIcon } from 'lucide-react';

import { Button } from '@/components/ui/button';
import { useCart } from '@/lib/cart';
import { formatPrice } from '@/lib/format';

import { createOrderAction } from '../actions';

type OrderFieldProps = {
	name: 'email' | 'address' | 'postcode';
	label: string;
	placeholder: string;
	maxLength: number;
} & Pick<
	React.ComponentProps<'input'>,
	'type' | 'autoComplete' | 'inputMode' | 'pattern' | 'title' | 'defaultValue'
>;

export function OrderField({ name, label, ...inputProps }: OrderFieldProps) {
	return (
		<label className='flex flex-col gap-1.5'>
			<span className='text-body-medium'>{label}</span>
			<input
				name={name}
				required
				className='h-(--size-control-md) rounded-md border border-border-default bg-bg-surface px-sm text-body-medium outline-none placeholder:text-text-placeholder focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50'
				{...inputProps}
			/>
		</label>
	);
}

export function OrderForm() {
	const router = useRouter();
	const { items, removeItem, clearItems } = useCart();
	const titleRef = useRef<HTMLHeadingElement>(null);
	const [errorMessage, setErrorMessage] = useState<string | null>(null);
	const [isPending, startTransition] = useTransition();
	const totalPrice = items.reduce((sum, { price, quantity }) => sum + price * quantity, 0);

	function handleRemove(productId: number) {
		removeItem(productId);
		titleRef.current?.focus();
	}

	function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
		event.preventDefault();
		setErrorMessage(null);
		const formData = new FormData(event.currentTarget);
		startTransition(async () => {
			const result = await createOrderAction({
				email: String(formData.get('email')),
				address: String(formData.get('address')),
				postcode: String(formData.get('postcode')),
				items: items.map(({ productId, quantity }) => ({ productId, quantity })),
			});
			if (result.orderId === null) {
				setErrorMessage(result.errorMessage);
				return;
			}
			clearItems();
			router.push(`/orders/${result.orderId}`);
		});
	}

	return (
		<aside
			aria-labelledby='order-form-title'
			className='flex flex-col gap-md rounded-lg border border-border-default bg-bg-surface p-xl'>
			<h2
				id='order-form-title'
				ref={titleRef}
				tabIndex={-1}
				className='text-heading-h3 outline-none'>
				주문서
			</h2>
			{items.length === 0 ? (
				<p className='text-body-small text-text-secondary'>주문할 상품을 [추가]해 주세요.</p>
			) : (
				<ul className='flex flex-col gap-2xs'>
					{items.map(({ productId, name, quantity }) => (
						<li key={productId} className='flex items-center justify-between gap-xs'>
							<span className='min-w-0 truncate text-body-medium'>{name}</span>
							<span className='flex shrink-0 items-center gap-2xs'>
								<span className='rounded-full bg-bg-inverse px-2.5 py-0.5 text-label-badge text-text-inverse tabular-nums'>
									{quantity}개
								</span>
								<Button
									type='button'
									variant='ghost'
									size='icon-sm'
									aria-label={`${name} 주문서에서 빼기`}
									onClick={() => handleRemove(productId)}>
									<XIcon />
								</Button>
							</span>
						</li>
					))}
				</ul>
			)}
			<hr className='border-divider' />
			<form onSubmit={handleSubmit} className='flex flex-col gap-md'>
				<OrderField
					name='email'
					label='이메일'
					type='email'
					autoComplete='email'
					placeholder='example@email.com'
					maxLength={255}
				/>
				<OrderField
					name='address'
					label='주소'
					autoComplete='street-address'
					placeholder='배송 받을 주소'
					maxLength={255}
				/>
				<OrderField
					name='postcode'
					label='우편번호'
					autoComplete='postal-code'
					inputMode='numeric'
					pattern='\d{5}'
					title='우편번호 5자리 숫자를 입력해 주세요.'
					placeholder='5자리'
					maxLength={30}
				/>
				<p className='rounded-md bg-bg-muted p-sm text-body-small leading-[1.6] text-text-subtle'>
					당일 오후 2시 이전 주문은 당일 일괄 배송되고, 오후 2시 이후 주문은 다음 날 배송됩니다.
					같은 이메일·주소의 주문은 한 번에 묶어서 보내드려요.
				</p>
				<p aria-live='polite' aria-atomic='true' className='flex items-center justify-between'>
					<span className='text-body-large'>총 금액</span>
					<span className='text-heading-h2 tabular-nums'>{formatPrice(totalPrice)}</span>
				</p>
				{errorMessage && (
					<p role='alert' className='text-body-small text-text-danger'>
						{errorMessage}
					</p>
				)}
				<Button type='submit' size='lg' disabled={items.length === 0 || isPending}>
					{isPending ? '주문하는 중…' : '결제하기'}
				</Button>
			</form>
		</aside>
	);
}
