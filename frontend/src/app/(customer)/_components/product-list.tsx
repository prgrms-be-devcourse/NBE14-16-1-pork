import type { Product } from '@/lib/products';

import { ProductItem } from './product-item';

const SKELETON_COUNT = 4;

// 상품 진열 그리드. 데이터는 페이지에서 한 번 받아 주문 패널과 함께 쓴다
export function ProductList({ products }: { products: Product[] }) {
	if (products.length === 0) {
		return (
			<p className='py-3xl text-center text-body-medium text-text-secondary'>
				판매 중인 원두가 없어요.
			</p>
		);
	}

	return (
		<ul className='grid grid-cols-2 gap-x-sm gap-y-2xl lg:gap-x-xl lg:gap-y-3xl'>
			{products.map((product) => (
				<ProductItem key={product.productId} product={product} />
			))}
		</ul>
	);
}

export function ProductListSkeleton() {
	return (
		<ul
			aria-busy='true'
			aria-label='원두 목록을 불러오는 중'
			className='grid grid-cols-2 gap-x-sm gap-y-2xl lg:gap-x-xl lg:gap-y-3xl'>
			{Array.from({ length: SKELETON_COUNT }, (_, index) => (
				<li key={index} className='flex flex-col gap-sm'>
					<div className='aspect-square bg-bg-placeholder' />
					<div className='h-4 w-2/3 rounded-sm bg-bg-placeholder' />
					<div className='h-3 w-full rounded-sm bg-bg-placeholder' />
					<div className='h-4 w-16 rounded-sm bg-bg-placeholder' />
				</li>
			))}
		</ul>
	);
}
