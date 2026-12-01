import { Suspense } from 'react';
import Link from 'next/link';

import { Button } from '@/components/ui/button';

import { AdminProductTable, AdminProductTableSkeleton } from './_components/admin-product-table';
import { AdminProductTableErrorBoundary } from './_components/admin-product-table-error-boundary';

// 관리자 상품 관리 (/admin/products): 삭제된 상품까지 모두 보여주고, 등록·수정·삭제로 이어진다
export default function AdminProductsPage() {
	return (
		<div className='flex flex-col gap-lg'>
			<div className='flex items-start justify-between gap-md'>
				<div>
					<h1 className='text-heading-h2'>상품 관리</h1>
					<p className='mt-2xs text-body-medium text-text-secondary'>
						삭제한 상품은 고객 화면에서 사라지지만 기존 주문 기록은 그대로 남습니다.
					</p>
				</div>
				<Button asChild>
					<Link href='/admin/products/new'>+ 상품 등록</Link>
				</Button>
			</div>
			<section
				aria-label='상품 목록'
				className='overflow-hidden rounded-lg border border-border-default bg-bg-surface'>
				<AdminProductTableErrorBoundary>
					<Suspense fallback={<AdminProductTableSkeleton />}>
						<AdminProductTable />
					</Suspense>
				</AdminProductTableErrorBoundary>
			</section>
		</div>
	);
}
