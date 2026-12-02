'use client';

import { useId, useState, useTransition } from 'react';
import { useRouter } from 'next/navigation';

import { Button } from '@/components/ui/button';
import { useCart } from '@/lib/cart';
import type { Product } from '@/lib/products';

import { createOrderAction } from '../actions';
import { OrderField } from './order-field';
import { OrderItems } from './order-items';
import { OrderPanel, OrderPanelSection, OrderTotal, ShippingNotice } from './order-panel';

// 원두 수량, 배송 정보, 주문을 한 패널에서 끝낸다
export function OrderForm({ products }: { products: Product[] }) {
	const router = useRouter();
	// 이전 화면이 숨겨진 채 남아 있어도 버튼이 이 폼을 제출하도록 id를 고유하게 만든다
	const formId = useId();
	const { items, clearItems } = useCart();
	const [errorMessage, setErrorMessage] = useState<string | null>(null);
	const [isPending, startTransition] = useTransition();
	// 저장해 둔 장바구니는 지난 방문 때 값이므로, 지금 판매 중인 원두와 현재 가격으로 맞춘다
	const prices = new Map(products.map(({ productId, price }) => [productId, price]));
	const orderItems = items.flatMap((item) => {
		const price = prices.get(item.productId);
		return price === undefined ? [] : [{ ...item, price }];
	});
	const count = orderItems.reduce((sum, { quantity }) => sum + quantity, 0);
	const totalPrice = orderItems.reduce((sum, { price, quantity }) => sum + price * quantity, 0);

	function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
		event.preventDefault();
		setErrorMessage(null);
		const form = event.currentTarget;
		// 브라우저 기본 말풍선 대신 각 입력칸 아래에 오류를 보여주고, 첫 오류 칸으로 옮긴다
		if (!form.checkValidity()) {
			form.querySelector<HTMLInputElement>(':invalid')?.focus();
			return;
		}
		const formData = new FormData(form);
		startTransition(async () => {
			const result = await createOrderAction({
				email: String(formData.get('email')),
				address: String(formData.get('address')),
				postcode: String(formData.get('postcode')),
				items: orderItems.map(({ productId, quantity }) => ({ productId, quantity })),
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
		<OrderPanel
			title='주문하기'
			count={count}
			totalPrice={totalPrice}
			openLabel='주문하기'
			footer={
				<>
					<ShippingNotice>
						오후 2시 전 주문은 오늘, 그 이후 주문은 다음 날 배송이 시작돼요. 같은 이메일과 주소로
						주문하시면 한 번에 묶어 보내드려요.
					</ShippingNotice>
					<OrderTotal count={count} totalPrice={totalPrice} />
					{errorMessage && (
						<p role='alert' className='text-body-small text-text-danger'>
							{errorMessage}
						</p>
					)}
					<Button
						type='submit'
						form={formId}
						size='lg'
						className='rounded-full'
						disabled={count === 0 || isPending}>
						{isPending ? '주문하는 중…' : count === 0 ? '원두를 담아 주세요' : '주문하기'}
					</Button>
				</>
			}
			items={<OrderItems products={products} />}>
			<OrderPanelSection>
				<form id={formId} onSubmit={handleSubmit} noValidate className='flex flex-col gap-md'>
					<OrderField
						name='email'
						label='이메일'
						type='email'
						autoComplete='email'
						placeholder='예: kim@example.com'
						pattern='[^\s@]+@[^\s@]+\.[^\s@]{2,}'
						maxLength={255}
						invalidMessage='이메일 형식이 맞지 않아요. 예: kim@example.com'
					/>
					<OrderField
						name='address'
						label='주소'
						autoComplete='street-address'
						placeholder='도로명 주소'
						maxLength={255}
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
						invalidMessage='우편번호는 숫자 5자리예요'
					/>
				</form>
			</OrderPanelSection>
		</OrderPanel>
	);
}
