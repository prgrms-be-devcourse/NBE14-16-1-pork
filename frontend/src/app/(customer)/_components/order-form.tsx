'use client';

import { useRef } from 'react';
import { XIcon } from 'lucide-react';

import { Button } from '@/components/ui/button';
import { useCart } from '@/lib/cart';
import { formatPrice } from '@/lib/format';

export function OrderForm() {
	const { items, removeItem } = useCart();
	const titleRef = useRef<HTMLHeadingElement>(null);
	const totalPrice = items.reduce((sum, { price, quantity }) => sum + price * quantity, 0);

	function handleRemove(productId: number) {
		removeItem(productId);
		titleRef.current?.focus();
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
			<p aria-live='polite' aria-atomic='true' className='flex items-center justify-between'>
				<span className='text-body-large'>총 금액</span>
				<span className='text-heading-h2 tabular-nums'>{formatPrice(totalPrice)}</span>
			</p>
		</aside>
	);
}
