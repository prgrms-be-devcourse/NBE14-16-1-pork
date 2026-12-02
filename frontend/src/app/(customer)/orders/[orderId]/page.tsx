import { Suspense } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import { notFound } from 'next/navigation';

import { Button } from '@/components/ui/button';
import { APIError } from '@/lib/api';
import { formatMonthDay, formatPrice } from '@/lib/format';
import { getOrder } from '@/lib/orders';

const ORDER_NOT_FOUND_CODE = 40402;

export default function OrderCompletePage({ params }: PageProps<'/orders/[orderId]'>) {
	return (
		<section className='mx-auto flex w-full max-w-150 flex-col gap-lg rounded-lg border border-border-default bg-bg-surface p-2xl'>
			<Suspense
				fallback={
					<p className='text-center text-body-medium text-text-secondary'>
						주문 정보를 불러오는 중…
					</p>
				}>
				{params.then(({ orderId }) => (
					<OrderComplete orderId={Number(orderId)} />
				))}
			</Suspense>
		</section>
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

async function OrderComplete({ orderId }: { orderId: number }) {
	const order = await findOrder(orderId);

	return (
		<>
			<div className='flex flex-col items-center gap-2.5'>
				<Image src='/icons/check-circle.svg' alt='' width={56} height={56} />
				<h1 className='text-[24px] font-bold'>주문이 접수되었습니다</h1>
				<p className='text-body-medium text-text-secondary'>주문번호 #{order.orderId}</p>
			</div>
			<p className='rounded-md bg-bg-muted p-sm text-body-small leading-[1.6] text-text-subtle'>
				배송 안내 — 이 주문은 {formatMonthDay(order.cutoffDate)} 오후 2시에 집계되어 그날 배송이
				시작됩니다.
			</p>
			<dl className='grid grid-cols-[96px_1fr] gap-y-xs text-body-medium'>
				<dt className='text-text-secondary'>이메일</dt>
				<dd className='break-all'>{order.email}</dd>
				<dt className='text-text-secondary'>주소</dt>
				<dd>{order.address}</dd>
				<dt className='text-text-secondary'>우편번호</dt>
				<dd>{order.postcode}</dd>
			</dl>
			<ul className='flex flex-col gap-lg border-t border-divider pt-lg text-body-medium'>
				{order.items.map(({ productId, productName, quantity, unitPrice }) => (
					<li key={productId} className='flex justify-between gap-md'>
						<span>
							{productName} × {quantity}
						</span>
						<span className='shrink-0 tabular-nums'>{formatPrice(unitPrice * quantity)}</span>
					</li>
				))}
			</ul>
			<p className='flex items-center justify-between border-t border-divider pt-md'>
				<span className='text-body-large'>총 결제 금액</span>
				<span className='text-heading-h2 tabular-nums'>{formatPrice(order.totalPrice)}</span>
			</p>
			<div className='grid grid-cols-2 gap-sm'>
				<Button asChild variant='outline'>
					<Link href={`/orders?${new URLSearchParams({ email: order.email })}`}>
						주문 내역 보기
					</Link>
				</Button>
				<Button asChild>
					<Link href='/'>계속 쇼핑하기</Link>
				</Button>
			</div>
		</>
	);
}
