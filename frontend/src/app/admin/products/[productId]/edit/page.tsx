import { Suspense } from 'react';
import { notFound } from 'next/navigation';

import { APIError } from '@/lib/api';
import { getProduct } from '@/lib/products';

import { ProductForm } from '../../_components/product-form';
import { ProductFormShell, ProductFormSkeleton } from '../../_components/product-form-shell';
import { ProductLoadErrorBoundary } from '../../_components/product-load-error-boundary';

// 없거나 삭제된 상품 (P-002)
const PRODUCT_NOT_FOUND_CODE = 40401;

function toProductId(value: string) {
	if (!/^\d+$/.test(value)) return null;
	const productId = Number(value);
	return Number.isSafeInteger(productId) && productId > 0 ? productId : null;
}

// 기존 상품 값을 불러와 폼에 채운다. 판매 중인 상품만 수정할 수 있다
async function EditProductForm({ params }: { params: Promise<{ productId: string }> }) {
	const productId = toProductId((await params).productId);
	if (productId === null) notFound();

	const product = await getProduct(productId).catch((error: unknown) => {
		if (error instanceof APIError && error.code === PRODUCT_NOT_FOUND_CODE) notFound();
		throw error;
	});

	return <ProductForm product={product} />;
}

// 관리자 상품 수정 (/admin/products/{productId}/edit)
export default function AdminProductEditPage({
	params,
}: PageProps<'/admin/products/[productId]/edit'>) {
	return (
		<ProductFormShell title='상품 수정'>
			<ProductLoadErrorBoundary>
				<Suspense fallback={<ProductFormSkeleton />}>
					<EditProductForm params={params} />
				</Suspense>
			</ProductLoadErrorBoundary>
		</ProductFormShell>
	);
}
