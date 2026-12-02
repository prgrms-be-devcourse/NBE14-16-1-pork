'use client';

import { useState, useTransition } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { XIcon } from 'lucide-react';

import { Button } from '@/components/ui/button';
import { useCart } from '@/lib/cart';
import { formatPrice } from '@/lib/format';
import type { Order } from '@/lib/orders';

import { OrderField } from '../../../../_components/order-form';
import { QuantityStepper } from '../../../../_components/quantity-stepper';
import { updateOrderAction } from '../../../actions';

export function OrderEditForm({ order }: { order: Order }) {
	const router = useRouter();
	const { items, changeQuantity, removeItem } = useCart();
	const [errorMessage, setErrorMessage] = useState<string | null>(null);
	const [isPending, startTransition] = useTransition();
	const historyPath = `/orders?${new URLSearchParams({ email: order.email })}`;

	const orderedItems = new Map(order.items.map((item) => [item.productId, item]));
	const totalPrice = items.reduce((sum, { productId, price, quantity }) => {
		const ordered = orderedItems.get(productId);
		const unitPrice = ordered && quantity <= ordered.quantity ? ordered.unitPrice : price;
		return sum + unitPrice * quantity;
	}, 0);

	function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
		event.preventDefault();
		setErrorMessage(null);
		const formData = new FormData(event.currentTarget);
		startTransition(async () => {
			const result = await updateOrderAction(order.orderId, {
				address: String(formData.get('address')),
				postcode: String(formData.get('postcode')),
				items: items.map(({ productId, quantity }) => ({ productId, quantity })),
			});
			if (result.errorMessage !== null) {
				setErrorMessage(result.errorMessage);
				return;
			}
			router.push(historyPath);
		});
	}

	return (
		<aside
			aria-labelledby='order-edit-form-title'
			className='flex flex-col gap-md rounded-lg border border-border-default bg-bg-surface p-xl'>
			<h2 id='order-edit-form-title' className='text-heading-h3'>
				수정서
			</h2>
			{items.length === 0 ? (
				<p className='text-body-small text-text-secondary'>주문할 상품을 [추가]해 주세요.</p>
			) : (
				<ul className='flex flex-col gap-xs'>
					{items.map(({ productId, name, quantity }) => (
						<li key={productId} className='flex flex-col gap-2xs'>
							<span className='flex items-center justify-between gap-xs'>
								<span className='min-w-0 truncate text-body-medium'>{name}</span>
								<Button
									type='button'
									variant='ghost'
									size='icon-sm'
									aria-label={`${name} 수정서에서 빼기`}
									onClick={() => removeItem(productId)}>
									<XIcon />
								</Button>
							</span>
							<div>
								<QuantityStepper
									value={quantity}
									onChange={(value) => changeQuantity(productId, value)}
									label={name}
								/>
							</div>
						</li>
					))}
				</ul>
			)}
			<hr className='border-divider' />
			<form onSubmit={handleSubmit} className='flex flex-col gap-md'>
				<dl className='flex flex-col gap-1.5'>
					<dt className='text-body-medium'>이메일 (변경 불가)</dt>
					<dd className='break-all text-body-medium text-text-secondary'>{order.email}</dd>
				</dl>
				<OrderField
					name='address'
					label='주소'
					autoComplete='street-address'
					placeholder='배송 받을 주소'
					maxLength={255}
					defaultValue={order.address}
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
					defaultValue={order.postcode}
				/>
				<p className='rounded-md bg-bg-muted p-sm text-body-small leading-[1.6] text-text-subtle'>
					수량을 줄이거나 그대로 둔 상품은 주문 당시 가격을 유지하고, 수량을 늘리거나 새로 담은
					상품은 현재 가격으로 계산됩니다.
				</p>
				<p aria-live='polite' aria-atomic='true' className='flex items-center justify-between'>
					<span className='text-body-large'>예상 금액</span>
					<span className='text-heading-h2 tabular-nums'>{formatPrice(totalPrice)}</span>
				</p>
				{errorMessage && (
					<p role='alert' className='text-body-small text-text-danger'>
						{errorMessage}
					</p>
				)}
				<div className='grid grid-cols-2 gap-sm'>
					<Button asChild variant='outline' size='lg'>
						<Link href={historyPath}>돌아가기</Link>
					</Button>
					<Button type='submit' size='lg' disabled={items.length === 0 || isPending}>
						{isPending ? '저장하는 중…' : '수정 저장'}
					</Button>
				</div>
			</form>
		</aside>
	);
}
