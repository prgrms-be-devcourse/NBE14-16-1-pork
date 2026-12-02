import { Suspense } from 'react';
import { notFound } from 'next/navigation';

import { APIError } from '@/lib/api';
import { CartProvider } from '@/lib/cart';
import { getOrder } from '@/lib/orders';
import { getProducts } from '@/lib/products';

import { ProductList, ProductListSkeleton } from '../../../_components/product-list';
import { ProductListErrorBoundary } from '../../../_components/product-list-error-boundary';
import { OrderEditForm } from './_components/order-edit-form';

const ORDER_NOT_FOUND_CODE = 40402;

export default function OrderEditPage({ params }: PageProps<'/orders/[orderId]/edit'>) {
	return (
		<Suspense
			fallback={
				<p className='text-center text-body-medium text-text-secondary'>주문 정보를 불러오는 중…</p>
			}>
			{params.then(({ orderId }) => (
				<OrderEdit orderId={Number(orderId)} />
			))}
		</Suspense>
	);
}

async function findOrder(orderId: number) {
	if (!Number.isInteger(orderId) || orderId <= 0) notFound();
	try {
		return await getOrder(orderId);
	} catch (error) {
		if (error instanceof APIError && error.code === ORDER_NOT_FOUND_CODE) notFound();
		throw error;
	}
}

async function OrderEdit({ orderId }: { orderId: number }) {
	const [order, products] = await Promise.all([findOrder(orderId), getProducts()]);
	const currentPrices = new Map(products.map(({ productId, price }) => [productId, price]));
	const initialItems = order.items.map(({ productId, productName, quantity, unitPrice }) => ({
		productId,
		name: productName,
		price: currentPrices.get(productId) ?? unitPrice,
		quantity,
	}));

	return (
		<CartProvider initialItems={initialItems}>
			<div className='flex flex-col gap-lg'>
				<h1 className='text-heading-h2'>주문 #{order.orderId} 수정</h1>
				<div className='grid grid-cols-1 items-start gap-xl lg:grid-cols-[minmax(0,1fr)_300px]'>
					<section
						aria-labelledby='product-list-title'
						className='rounded-lg border border-border-default bg-bg-surface px-lg py-xl'>
						<h2 id='product-list-title' className='text-heading-h3'>
							상품 목록
						</h2>
						<p className='mt-2xs border-b border-divider pb-sm text-body-small text-text-secondary'>
							수정서에 담을 원두의 수량을 정하고 [추가]를 누르세요.
						</p>
						<ProductListErrorBoundary>
							<Suspense fallback={<ProductListSkeleton />}>
								<ProductList />
							</Suspense>
						</ProductListErrorBoundary>
					</section>
					<OrderEditForm order={order} />
				</div>
			</div>
		</CartProvider>
	);
}
