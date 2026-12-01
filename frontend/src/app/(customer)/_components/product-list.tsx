import { getProducts } from '@/lib/products';

import { ProductItem } from './product-item';

const SKELETON_COUNT = 4;

// 요청마다 최신 상품을 가져온다. 페이지에서 <Suspense>로 감싸 스트리밍한다
export async function ProductList() {
	const products = await getProducts();

	if (products.length === 0) {
		return (
			<p className='py-3xl text-center text-body-medium text-text-secondary'>
				판매 중인 상품이 없습니다.
			</p>
		);
	}

	return (
		<ul>
			{products.map((product) => (
				<ProductItem key={product.productId} product={product} />
			))}
		</ul>
	);
}

export function ProductListSkeleton() {
	return (
		<ul aria-busy='true' aria-label='상품 목록을 불러오는 중'>
			{Array.from({ length: SKELETON_COUNT }, (_, index) => (
				<li
					key={index}
					className='flex items-center gap-md border-b border-divider py-md last:border-b-0'>
					<div className='size-14 shrink-0 rounded-sm bg-bg-placeholder' />
					<div className='flex flex-1 flex-col gap-2xs'>
						<div className='h-3 w-12 rounded-sm bg-bg-placeholder' />
						<div className='h-4 w-40 rounded-sm bg-bg-placeholder' />
					</div>
					<div className='h-(--size-control-sm) w-60 rounded-md bg-bg-placeholder' />
				</li>
			))}
		</ul>
	);
}
