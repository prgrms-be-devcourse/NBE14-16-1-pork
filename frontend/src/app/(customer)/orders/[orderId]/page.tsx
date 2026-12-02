import { Suspense } from 'react';
import Link from 'next/link';
import { notFound } from 'next/navigation';
import { CheckIcon, InfoIcon } from 'lucide-react';

import { Button } from '@/components/ui/button';
import { APIError } from '@/lib/api';
import { formatPrice } from '@/lib/format';
import { formatShipDay } from '@/lib/kst-date';
import { getOrder } from '@/lib/orders';

const ORDER_NOT_FOUND_CODE = 40402;

export default function OrderCompletePage({ params }: PageProps<'/orders/[orderId]'>) {
	return (
		<div className='px-md py-2xl lg:py-4xl'>
			<article
				aria-labelledby='order-complete-title'
				className='mx-auto flex w-full max-w-130 flex-col lg:rounded-xl lg:border lg:border-border-subtle lg:px-xl lg:pt-2xl lg:pb-xl'>
				<div className='flex flex-col items-center gap-sm pb-xl text-center'>
					<span className='flex size-(--size-control-md) items-center justify-center rounded-full border-2 border-border-strong'>
						<CheckIcon aria-hidden='true' className='size-5.5' strokeWidth={3} />
					</span>
					<h1 id='order-complete-title' className='text-heading-h2'>
						주문이 완료됐어요
					</h1>
				</div>
				{/* "불러오는 중" 문구 대신 같은 모양의 뼈대를 보여 깜빡임을 줄인다 */}
				<Suspense fallback={<OrderDetailSkeleton />}>
					{params.then(({ orderId }) => (
						<OrderDetail orderId={Number(orderId)} />
					))}
				</Suspense>
				<div className='flex justify-center pt-xl'>
					<Button asChild className='rounded-full px-xl'>
						<Link href='/'>더 둘러보기</Link>
					</Button>
				</div>
			</article>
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

async function OrderDetail({ orderId }: { orderId: number }) {
	const order = await findOrder(orderId);
	const historyPath = `/orders?${new URLSearchParams({ email: order.email })}`;

	return (
		<>
			<p className='grid grid-cols-[16px_1fr] items-start gap-xs rounded-lg bg-bg-muted p-sm text-body-small text-text-subtle'>
				<InfoIcon aria-hidden='true' className='mt-0.5 size-4' />
				<span>
					<strong className='text-text-primary'>
						{formatShipDay(order.cutoffDate)} 배송이 시작돼요.
					</strong>{' '}
					오후 2시 전까지는{' '}
					<Link href={historyPath} className='underline underline-offset-3'>
						주문 내역
					</Link>
					에서 수정하거나 취소할 수 있어요.
				</span>
			</p>
			<section
				aria-labelledby='order-items-title'
				className='flex flex-col gap-sm border-b border-divider py-lg'>
				<h2 id='order-items-title' className='text-body-medium font-bold'>
					주문 상품
				</h2>
				<ul className='flex flex-col gap-xs text-body-medium'>
					{order.items.map(({ productId, productName, quantity, unitPrice }) => (
						<li key={productId} className='grid grid-cols-[minmax(0,1fr)_auto_80px] gap-sm'>
							<span>{productName}</span>
							<span className='text-text-secondary tabular-nums'>{quantity}개</span>
							<span className='text-right tabular-nums'>{formatPrice(unitPrice * quantity)}</span>
						</li>
					))}
				</ul>
				<p className='flex items-baseline justify-between border-t border-dashed border-divider pt-sm'>
					<span className='text-body-large'>합계</span>
					<span className='text-heading-h3 tabular-nums'>{formatPrice(order.totalPrice)}</span>
				</p>
			</section>
			<section aria-labelledby='order-shipping-title' className='flex flex-col gap-sm pt-lg'>
				<h2 id='order-shipping-title' className='text-body-medium font-bold'>
					배송 정보
				</h2>
				<dl className='grid grid-cols-[72px_1fr] gap-x-sm gap-y-xs text-body-medium'>
					<dt className='text-text-secondary'>이메일</dt>
					<dd className='break-all'>{order.email}</dd>
					<dt className='text-text-secondary'>주소</dt>
					<dd>{order.address}</dd>
					<dt className='text-text-secondary'>우편번호</dt>
					<dd>{order.postcode}</dd>
				</dl>
			</section>
		</>
	);
}

function OrderDetailSkeleton() {
	return (
		<div aria-busy='true' aria-label='주문 정보를 불러오는 중' className='flex flex-col gap-lg'>
			<div className='h-11 rounded-lg bg-bg-muted' />
			<div className='flex flex-col gap-xs'>
				<div className='h-4 w-20 rounded-sm bg-bg-placeholder' />
				<div className='h-4 w-full rounded-sm bg-bg-placeholder' />
				<div className='h-4 w-full rounded-sm bg-bg-placeholder' />
			</div>
			<div className='flex flex-col gap-xs'>
				<div className='h-4 w-20 rounded-sm bg-bg-placeholder' />
				<div className='h-4 w-3/4 rounded-sm bg-bg-placeholder' />
				<div className='h-4 w-2/3 rounded-sm bg-bg-placeholder' />
			</div>
		</div>
	);
}
