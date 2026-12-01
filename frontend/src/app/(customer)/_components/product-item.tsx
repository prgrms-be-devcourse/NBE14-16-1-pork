'use client';

import { useState } from 'react';
import Image from 'next/image';

import { Button } from '@/components/ui/button';
import { useCart } from '@/lib/cart';
import { formatPrice } from '@/lib/format';
import type { Product } from '@/lib/products';

import { QuantityStepper } from './quantity-stepper';

// 백엔드에 카테고리가 없어 피그마의 분류 문구를 고정으로 쓴다
const CATEGORY_LABEL = '커피콩';
const THUMBNAIL_SIZE = 56;

export function ProductItem({ product }: { product: Product }) {
	const { addItem } = useCart();
	const [quantity, setQuantity] = useState(1);
	const { productId, name, price, imageUrl } = product;

	function handleAdd() {
		addItem({ productId, name, price, quantity });
		setQuantity(1);
	}

	return (
		<li className='flex items-center gap-md border-b border-divider py-md last:border-b-0'>
			{imageUrl ? (
				// 관리자가 입력한 외부 이미지 주소를 그대로 보여주므로 최적화(remotePatterns)를 쓰지 않는다
				<Image
					src={imageUrl}
					alt={name}
					width={THUMBNAIL_SIZE}
					height={THUMBNAIL_SIZE}
					unoptimized
					className='size-14 shrink-0 rounded-sm object-cover'
				/>
			) : (
				<div
					aria-hidden='true'
					className='flex size-14 shrink-0 items-center justify-center rounded-sm bg-bg-placeholder text-caption text-text-secondary'>
					이미지
				</div>
			)}
			<div className='min-w-0 flex-1'>
				<p className='text-caption text-text-secondary'>{CATEGORY_LABEL}</p>
				<p className='truncate text-body-large'>{name}</p>
			</div>
			<p className='text-body-medium-strong tabular-nums'>{formatPrice(price)}</p>
			<QuantityStepper value={quantity} onChange={setQuantity} label={name} />
			<Button
				type='button'
				variant='outline'
				aria-label={`${name} 주문서에 추가`}
				onClick={handleAdd}>
				추가
			</Button>
		</li>
	);
}
