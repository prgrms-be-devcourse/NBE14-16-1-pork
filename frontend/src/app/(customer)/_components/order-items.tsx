'use client';

import { useCart } from '@/lib/cart';
import { cn } from '@/lib/utils';
import { formatPrice } from '@/lib/format';
import type { Product } from '@/lib/products';

import { QuantityStepper } from './quantity-stepper';

type OrderItemsProps = {
	products: Product[];
	// 주문 수정에서는 주문 당시 가격을 유지하는 상품이 있어 금액 계산을 바꿀 수 있다
	linePrice?: (productId: number, quantity: number, currentPrice: number) => number;
	// 주문 수정에서 판매가 끝난 원두: 상품 번호 → 처음 주문한 수량(이 수량까지만 담을 수 있다)
	discontinued?: Map<number, number>;
};

// 판매 중인 원두를 한 줄씩 늘 보여 주고, 수량은 여기서만 바꾼다
export function OrderItems({ products, linePrice, discontinued }: OrderItemsProps) {
	const { items, setQuantity } = useCart();
	const quantities = new Map(items.map(({ productId, quantity }) => [productId, quantity]));

	if (products.length === 0) {
		return <p className='py-md text-body-small text-text-secondary'>판매 중인 원두가 없어요.</p>;
	}

	return (
		<ul className='flex flex-col'>
			{products.map(({ productId, name, price }) => {
				const quantity = quantities.get(productId) ?? 0;
				const maxQuantity = discontinued?.get(productId);
				const amount =
					quantity > 0 ? (linePrice?.(productId, quantity, price) ?? price * quantity) : price;
				return (
					<li
						key={productId}
						className='grid min-h-12 grid-cols-[minmax(0,1fr)_auto_72px] items-center gap-sm border-t border-divider first:border-t-0'>
						<span
							className={cn(
								'py-xs text-body-medium',
								quantity > 0 ? 'font-medium text-text-primary' : 'text-text-secondary'
							)}>
							{name}
							{maxQuantity !== undefined && (
								<span className='block text-caption text-text-secondary'>
									판매 종료 · 최대 {maxQuantity}개
								</span>
							)}
						</span>
						<QuantityStepper
							value={quantity}
							min={0}
							max={maxQuantity}
							label={name}
							onChange={(value) => setQuantity({ productId, name, price, quantity: value })}
						/>
						<span
							className={cn(
								'text-right text-body-medium tabular-nums',
								quantity > 0 ? 'font-bold text-text-primary' : 'text-text-secondary'
							)}>
							{formatPrice(amount)}
						</span>
					</li>
				);
			})}
		</ul>
	);
}
