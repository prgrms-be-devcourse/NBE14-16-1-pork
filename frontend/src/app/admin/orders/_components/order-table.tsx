import type { ReactNode } from 'react';

import {
	getAdminOrders,
	hasSearchCondition,
	ORDER_STATUS_LABELS,
	PAGE_SIZE,
	toSearchQuery,
	type AdminOrder,
	type AdminOrderSearch,
	type OrderStatus,
} from '@/lib/admin-orders';
import { formatCount, formatMonthDayTime, formatPrice } from '@/lib/format';
import { cn } from '@/lib/utils';

import { TABLE_FRAME_HEIGHT_CLASS, TABLE_FRAME_STYLE } from './order-layout';
import { OrderEmptyState, type EmptyReason } from './order-empty-state';
import { OrderPagination, OrderPaginationSkeleton } from './order-pagination';

const COLUMNS = [
	{ label: '주문번호', width: 'w-[90px]' },
	{ label: '주문일시', width: 'w-[120px]' },
	{ label: '이메일' },
	{ label: '상품' },
	{ label: '금액', width: 'w-[110px]' },
	{ label: '주소 · 우편번호' },
	{ label: '상태', width: 'w-[100px]' },
	{ label: '배송번호', width: 'w-[90px]' },
];

const HEAD_CELL_CLASS =
	'h-(--table-head-height) px-sm text-left text-body-medium font-regular text-text-secondary first:pl-md last:pr-md';
const CELL_CLASS = 'h-(--table-row-height) px-sm text-body-medium first:pl-md last:pr-md';

const BADGE_CLASS: Record<OrderStatus, string> = {
	PENDING: 'border-bg-inverse bg-bg-inverse text-text-inverse',
	CONFIRMED: 'border-border-strong text-text-primary',
	CANCELED: 'border-dashed border-border-disabled text-text-secondary',
};

function TableColumns() {
	return (
		<colgroup>
			{COLUMNS.map(({ label, width }) => (
				<col key={label} className={width} />
			))}
		</colgroup>
	);
}

function TableHead() {
	return (
		<thead className='border-b border-border-subtle bg-bg-subtle'>
			<tr>
				{COLUMNS.map(({ label }) => (
					<th key={label} scope='col' className={HEAD_CELL_CLASS}>
						{label}
					</th>
				))}
			</tr>
		</thead>
	);
}

function StatusBadge({ status }: { status: OrderStatus }) {
	return (
		<span
			className={cn(
				'inline-flex w-[72px] items-center justify-center rounded-full border py-0.5 text-label-badge',
				BADGE_CLASS[status]
			)}>
			{ORDER_STATUS_LABELS[status]}
		</span>
	);
}

function summarizeItems(items: AdminOrder['items']) {
	const [first, ...rest] = items;
	if (first === undefined) return '-';
	return rest.length === 0
		? `${first.productName} ${first.quantity}개`
		: `${first.productName} 외 ${rest.length}건`;
}

function OrderRow({ order }: { order: AdminOrder }) {
	const { orderId, createdAt, email, items, totalPrice, address, postcode, status, shipmentId } =
		order;
	const itemSummary = summarizeItems(items);
	const destination = `${address} · ${postcode}`;

	return (
		<tr className='border-b border-border-subtle last:border-b-0'>
			<td className={cn(CELL_CLASS, 'tabular-nums')}>#{orderId}</td>
			<td className={cn(CELL_CLASS, 'tabular-nums')}>{formatMonthDayTime(createdAt)}</td>
			<td className={CELL_CLASS}>
				<p className='truncate' title={email}>
					{email}
				</p>
			</td>
			<td className={CELL_CLASS}>
				<p className='truncate' title={itemSummary}>
					{itemSummary}
				</p>
			</td>
			<td className={cn(CELL_CLASS, 'tabular-nums')}>{formatPrice(totalPrice)}</td>
			<td className={CELL_CLASS}>
				<p className='truncate' title={destination}>
					{destination}
				</p>
			</td>
			<td className={CELL_CLASS}>
				<StatusBadge status={status} />
			</td>
			<td className={cn(CELL_CLASS, 'tabular-nums')}>
				{shipmentId === null ? '-' : `#S-${shipmentId}`}
			</td>
		</tr>
	);
}

function TableFrame({
	caption,
	children,
	overlay,
}: {
	caption: string;
	children?: ReactNode;
	overlay?: ReactNode;
}) {
	return (
		<section
			aria-label='주문 목록'
			style={TABLE_FRAME_STYLE}
			className={cn(
				'relative overflow-hidden rounded-lg border border-border-default bg-bg-surface',
				TABLE_FRAME_HEIGHT_CLASS
			)}>
			<div className='h-full overflow-x-auto overflow-y-hidden'>
				<table className='w-full min-w-[960px] table-fixed'>
					<caption className='sr-only'>{caption}</caption>
					<TableColumns />
					<TableHead />
					{children}
				</table>
			</div>
			{overlay && (
				<div className='absolute inset-x-0 top-(--table-head-height) bottom-0 flex items-center justify-center'>
					{overlay}
				</div>
			)}
		</section>
	);
}

function ResultCount({ children }: { children: ReactNode }) {
	return (
		<p aria-live='polite' className='h-5 text-body-small text-text-secondary'>
			{children}
		</p>
	);
}

function emptyReason(search: AdminOrderSearch, totalElements: number): EmptyReason {
	if (totalElements > 0) return 'beyondLastPage';
	return hasSearchCondition(search) ? 'noMatch' : 'noOrders';
}

export async function OrderTable({ search }: { search: AdminOrderSearch }) {
	const { orders, page, totalElements, totalPages } = await getAdminOrders(search);

	return (
		<div className='flex flex-col gap-sm'>
			<ResultCount>총 {formatCount(totalElements)}</ResultCount>
			<TableFrame
				caption='주문 목록'
				overlay={
					orders.length === 0 && <OrderEmptyState reason={emptyReason(search, totalElements)} />
				}>
				{orders.length > 0 && (
					<tbody key={toSearchQuery(search)}>
						{orders.map((order) => (
							<OrderRow key={order.orderId} order={order} />
						))}
					</tbody>
				)}
			</TableFrame>
			<OrderPagination page={page} totalPages={totalPages} />
		</div>
	);
}

export function OrderTableSkeleton() {
	return (
		<div className='flex flex-col gap-sm'>
			<ResultCount>
				<span className='inline-block h-4 w-16 rounded-sm bg-bg-placeholder' />
			</ResultCount>
			<TableFrame caption='주문 목록을 불러오는 중'>
				<tbody aria-busy='true'>
					{Array.from({ length: PAGE_SIZE }, (_, index) => (
						<tr key={index} className='border-b border-border-subtle last:border-b-0'>
							{COLUMNS.map(({ label }) => (
								<td key={label} className={CELL_CLASS}>
									<div className='h-4 w-3/4 rounded-sm bg-bg-placeholder' />
								</td>
							))}
						</tr>
					))}
				</tbody>
			</TableFrame>
			<OrderPaginationSkeleton />
		</div>
	);
}
