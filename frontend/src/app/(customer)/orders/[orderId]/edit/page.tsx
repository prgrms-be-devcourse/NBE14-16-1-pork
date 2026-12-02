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
		<div className='mx-auto w-full max-w-(--size-screen) px-md py-2xl lg:px-xl lg:py-4xl'>
			<ProductListErrorBoundary>
				{/* "불러오는 중" 문구 대신 최종 화면과 같은 모양의 뼈대를 보여 깜빡임을 줄인다 */}
				<Suspense fallback={<EditLayout title='주문 수정' list={<ProductListSkeleton />} />}>
					{params.then(({ orderId }) => (
						<OrderEdit orderId={Number(orderId)} />
					))}
				</Suspense>
			</ProductListErrorBoundary>
		</div>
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
	// 주문한 뒤 판매가 끝난 원두도 수량을 줄이거나 뺄 수 있게 주문 패널에 함께 보여준다.
	// 늘릴 수는 없으므로(백엔드도 거절) 처음 주문한 수량을 상한으로 둔다
	const discontinuedItems = order.items.filter(({ productId }) => !currentPrices.has(productId));
	const discontinued = new Map(
		discontinuedItems.map(({ productId, quantity }) => [productId, quantity])
	);
	const panelProducts = [
		...products,
		...discontinuedItems.map(({ productId, productName, unitPrice }) => ({
			productId,
			name: productName,
			price: unitPrice,
			description: null,
			imageUrl: null,
		})),
	];

	return (
		<CartProvider initialItems={initialItems}>
			<EditLayout
				title={`주문 #${order.orderId} 수정`}
				list={<ProductList products={products} />}
				panel={<OrderEditForm order={order} products={panelProducts} discontinued={discontinued} />}
			/>
		</CartProvider>
	);
}

function EditLayout({
	title,
	list,
	panel,
}: {
	title: string;
	list: React.ReactNode;
	panel?: React.ReactNode;
}) {
	return (
		<div className='flex flex-col gap-xl'>
			<h1 className='text-heading-h2'>{title}</h1>
			<div className='grid grid-cols-1 items-start gap-4xl lg:grid-cols-[minmax(0,1fr)_var(--size-order-panel)]'>
				<section aria-label='원두 목록'>{list}</section>
				{panel}
			</div>
		</div>
	);
}
