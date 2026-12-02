'use client';

import { useId, useState, useTransition } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';

import { Button } from '@/components/ui/button';
import { useCart } from '@/lib/cart';
import type { Order } from '@/lib/orders';
import type { Product } from '@/lib/products';

import { OrderField } from '../../../../_components/order-field';
import { OrderItems } from '../../../../_components/order-items';
import {
	OrderPanel,
	OrderPanelSection,
	OrderTotal,
	ShippingNotice,
} from '../../../../_components/order-panel';
import { updateOrderAction } from '../../../actions';

type OrderEditFormProps = {
	order: Order;
	products: Product[];
	// 판매가 끝난 원두: 상품 번호 → 처음 주문한 수량
	discontinued: Map<number, number>;
};

export function OrderEditForm({ order, products, discontinued }: OrderEditFormProps) {
	const router = useRouter();
	// 이전 화면이 숨겨진 채 남아 있어도 버튼이 이 폼을 제출하도록 id를 고유하게 만든다
	const formId = useId();
	const { items } = useCart();
	const [errorMessage, setErrorMessage] = useState<string | null>(null);
	const [isPending, startTransition] = useTransition();
	const historyPath = `/orders?${new URLSearchParams({ email: order.email })}`;

	// 수량을 줄이거나 그대로 둔 상품은 주문 당시 가격, 늘리거나 새로 담은 상품은 현재 가격으로 계산한다
	const orderedItems = new Map(order.items.map((item) => [item.productId, item]));
	function linePrice(productId: number, quantity: number, currentPrice: number) {
		const ordered = orderedItems.get(productId);
		const unitPrice = ordered && quantity <= ordered.quantity ? ordered.unitPrice : currentPrice;
		return unitPrice * quantity;
	}
	const count = items.reduce((sum, { quantity }) => sum + quantity, 0);
	const totalPrice = items.reduce(
		(sum, { productId, price, quantity }) => sum + linePrice(productId, quantity, price),
		0
	);

	function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
		event.preventDefault();
		setErrorMessage(null);
		const form = event.currentTarget;
		if (!form.checkValidity()) {
			form.querySelector<HTMLInputElement>(':invalid')?.focus();
			return;
		}
		const formData = new FormData(form);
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
		<OrderPanel
			title='주문 수정'
			count={count}
			totalPrice={totalPrice}
			openLabel='수정하기'
			footer={
				<>
					<ShippingNotice>
						수량을 줄이거나 그대로 둔 원두는 주문할 때 가격 그대로, 수량을 늘리거나 새로 담은 원두는
						지금 가격으로 계산돼요.
					</ShippingNotice>
					<OrderTotal count={count} totalPrice={totalPrice} label='예상 금액' />
					{errorMessage && (
						<p role='alert' className='text-body-small text-text-danger'>
							{errorMessage}
						</p>
					)}
					<div className='grid grid-cols-2 gap-sm'>
						<Button asChild variant='outline' size='lg' className='rounded-full'>
							<Link href={historyPath}>돌아가기</Link>
						</Button>
						<Button
							type='submit'
							form={formId}
							size='lg'
							className='rounded-full'
							disabled={count === 0 || isPending}>
							{isPending ? '저장하는 중…' : '수정 저장'}
						</Button>
					</div>
				</>
			}
			items={<OrderItems products={products} linePrice={linePrice} discontinued={discontinued} />}>
			<OrderPanelSection>
				<form id={formId} onSubmit={handleSubmit} noValidate className='flex flex-col gap-md'>
					<div className='flex flex-col gap-1.5'>
						<p className='text-body-medium-strong'>이메일</p>
						<p className='break-all text-body-medium text-text-secondary'>
							{order.email} <span className='text-caption'>(변경할 수 없어요)</span>
						</p>
					</div>
					<OrderField
						name='address'
						label='주소'
						autoComplete='street-address'
						placeholder='도로명 주소'
						maxLength={255}
						defaultValue={order.address}
						invalidMessage='받으실 주소를 적어 주세요'
					/>
					<OrderField
						name='postcode'
						label='우편번호'
						autoComplete='postal-code'
						inputMode='numeric'
						pattern='\d{5}'
						placeholder='숫자 5자리'
						maxLength={5}
						defaultValue={order.postcode}
						invalidMessage='우편번호는 숫자 5자리예요'
					/>
				</form>
			</OrderPanelSection>
		</OrderPanel>
	);
}
