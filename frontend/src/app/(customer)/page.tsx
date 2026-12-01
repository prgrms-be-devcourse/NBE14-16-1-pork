import { Suspense } from 'react';

import { OrderForm } from './_components/order-form';
import { ProductList, ProductListSkeleton } from './_components/product-list';
import { ProductListErrorBoundary } from './_components/product-list-error-boundary';

// 고객 메인 페이지 (/): 왼쪽 상품 목록, 오른쪽 주문서
export default function CustomerHomePage() {
	return (
		<div className='grid grid-cols-1 items-start gap-xl lg:grid-cols-[minmax(0,1fr)_300px]'>
			<section
				aria-labelledby='product-list-title'
				className='rounded-lg border border-border-default bg-bg-surface px-lg py-xl'>
				<h1 id='product-list-title' className='text-heading-h2'>
					상품 목록
				</h1>
				<p className='mt-2xs border-b border-divider pb-sm text-body-small text-text-secondary'>
					원하는 원두의 수량을 정하고 [추가]를 누르세요.
				</p>
				<ProductListErrorBoundary>
					<Suspense fallback={<ProductListSkeleton />}>
						<ProductList />
					</Suspense>
				</ProductListErrorBoundary>
			</section>
			<OrderForm />
		</div>
	);
}
