import Image from 'next/image';

import { formatPrice } from '@/lib/format';
import type { Product } from '@/lib/products';

const IMAGE_SIZE = 560;

// 상품 카드는 진열만 하고, 담기와 수량 조절은 주문 패널에서 한다
export function ProductItem({ product }: { product: Product }) {
	const { name, price, description, imageUrl } = product;

	return (
		<li className='flex flex-col gap-sm'>
			<div className='aspect-square overflow-hidden bg-bg-muted'>
				{imageUrl ? (
					// 관리자가 입력한 외부 이미지 주소를 그대로 보여주므로 최적화(remotePatterns)를 쓰지 않는다
					<Image
						src={imageUrl}
						alt={name}
						width={IMAGE_SIZE}
						height={IMAGE_SIZE}
						unoptimized
						className='size-full scale-105 object-cover'
					/>
				) : (
					<div
						aria-hidden='true'
						className='flex size-full items-center justify-center bg-bg-placeholder text-caption text-text-secondary'>
						이미지 준비 중
					</div>
				)}
			</div>
			<div className='flex flex-col gap-2xs'>
				<h3 className='text-heading-h4'>{name}</h3>
				{description && (
					<p className='line-clamp-2 text-body-medium text-text-secondary'>{description}</p>
				)}
			</div>
			<p className='mt-auto text-heading-h4 tabular-nums'>{formatPrice(price)}</p>
		</li>
	);
}
