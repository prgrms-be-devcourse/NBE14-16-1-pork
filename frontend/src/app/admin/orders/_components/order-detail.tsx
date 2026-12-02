import type { ReactNode } from 'react';

import { getAdminOrder, type AdminOrderDetail } from '@/lib/admin-orders';
import { APIError } from '@/lib/api';
import { formatFullDate, formatFullDateTime, formatPrice, formatTime } from '@/lib/format';
import { CUTOFF_HOUR } from '@/lib/kst-date';

import { OrderDetailHeader } from './order-detail-header';

async function findAdminOrder(orderId: number) {
	try {
		return await getAdminOrder(orderId);
	} catch (error) {
		if (error instanceof APIError && error.status === 404) return null;
		throw error;
	}
}

function DetailSection({ title, children }: { title: string; children: ReactNode }) {
	return (
		<section>
			<h3 className='border-b border-border-subtle pb-xs text-heading-h4'>{title}</h3>
			<div className='pt-md'>{children}</div>
		</section>
	);
}

function DetailField({ label, children }: { label: string; children: ReactNode }) {
	return (
		<div className='grid grid-cols-[5rem_minmax(0,1fr)] gap-md text-body-medium'>
			<dt className='text-text-secondary'>{label}</dt>
			<dd className='break-all'>{children}</dd>
		</div>
	);
}

function OrderItems({ order }: { order: AdminOrderDetail }) {
	return (
		<DetailSection title='주문 상품'>
			<table className='w-full text-body-medium'>
				<thead className='sr-only'>
					<tr>
						<th scope='col'>상품</th>
						<th scope='col'>단가 × 수량</th>
						<th scope='col'>금액</th>
					</tr>
				</thead>
				<tbody>
					{order.items.map(({ productId, productName, quantity, unitPrice }) => (
						<tr key={productId}>
							<td className='py-xs pr-md align-top break-all'>{productName}</td>
							<td className='py-xs pr-md text-right align-top whitespace-nowrap text-text-secondary tabular-nums'>
								{formatPrice(unitPrice)} <span className='text-[0.75em]'>×</span> {quantity}
							</td>
							<td className='w-24 py-xs text-right align-top whitespace-nowrap tabular-nums'>
								{formatPrice(unitPrice * quantity)}
							</td>
						</tr>
					))}
				</tbody>
				<tfoot>
					<tr>
						<th scope='row' colSpan={2} className='pt-sm text-left font-bold'>
							합계
						</th>
						<td className='pt-sm text-right font-bold whitespace-nowrap tabular-nums'>
							{formatPrice(order.totalPrice)}
						</td>
					</tr>
				</tfoot>
			</table>
		</DetailSection>
	);
}

export async function OrderDetail({ orderId }: { orderId: number }) {
	const order = await findAdminOrder(orderId);

	if (order === null) {
		return (
			<>
				<OrderDetailHeader orderId={orderId} />
				<p role='alert' className='px-xl py-2xl text-center text-body-medium text-text-secondary'>
					주문을 찾을 수 없습니다.
				</p>
			</>
		);
	}

	return (
		<>
			<OrderDetailHeader orderId={order.orderId} status={order.status} />
			<div className='flex flex-col gap-2xl px-xl pt-2xl pb-2xl'>
				<DetailSection title='주문 정보'>
					<dl className='flex flex-col gap-sm'>
						<DetailField label='주문 일시'>{formatFullDateTime(order.createdAt)}</DetailField>
						<DetailField label='이메일'>{order.email}</DetailField>
					</dl>
				</DetailSection>
				<DetailSection title='배송'>
					<dl className='flex flex-col gap-sm'>
						<DetailField label='주소'>{order.address}</DetailField>
						<DetailField label='우편번호'>
							<span className='tabular-nums'>{order.postcode}</span>
						</DetailField>
						<DetailField label='집계'>
							{formatFullDate(order.cutoffDate)} {formatTime(CUTOFF_HOUR, 0)}
						</DetailField>
						<DetailField label='배송번호'>
							<span className='tabular-nums'>
								{order.shipmentId === null ? '-' : `#S-${order.shipmentId}`}
							</span>
						</DetailField>
					</dl>
				</DetailSection>
				<OrderItems order={order} />
			</div>
		</>
	);
}
