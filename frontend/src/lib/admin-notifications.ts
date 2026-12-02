import { API_BASE_URL } from '@/lib/env';
import { formatCount, formatMonthDay, formatPrice } from '@/lib/format';

// 관리자 실시간 알림(SSE) 구독 주소. 공통 응답 형식({code, message, content}) 없이 이벤트가 이어서 온다
export const ADMIN_NOTIFICATION_STREAM_URL = `${API_BASE_URL}/api/v1/admin/notifications/stream`;

export const ORDER_CREATED_EVENT = 'order-created';
export const ORDER_UPDATED_EVENT = 'order-updated';
export const ORDER_CANCELED_EVENT = 'order-canceled';
export const SHIPMENTS_MERGED_EVENT = 'shipments-merged';

// 화면에 띄울 알림 한 건
export type AdminNotification = {
	id: string;
	title: string;
	description: string;
	href: string;
	linkLabel: string;
};

type FieldTypes = { integer: number; number: number; string: string };
type FieldSpec = Record<string, keyof FieldTypes>;
type DataOf<S extends FieldSpec> = { [K in keyof S]: FieldTypes[S[K]] };

// 서버가 보낸 데이터의 모양이 달라도 화면이 깨지지 않도록 먼저 확인한다
function hasFields<S extends FieldSpec>(data: unknown, spec: S): data is DataOf<S> {
	if (typeof data !== 'object' || data === null) return false;
	const record = data as Record<string, unknown>;
	return Object.entries(spec).every(([key, type]) =>
		type === 'integer' ? Number.isInteger(record[key]) : typeof record[key] === type
	);
}

function orderLink(orderId: number) {
	return { href: `/admin/orders?orderId=${orderId}`, linkLabel: '주문 보기' };
}

function toOrderCreatedNotification(data: unknown): AdminNotification | null {
	if (!hasFields(data, { orderId: 'integer', email: 'string', totalPrice: 'number' })) return null;
	return {
		id: `${ORDER_CREATED_EVENT}-${data.orderId}`,
		title: `새 주문 #${data.orderId}`,
		description: `${data.email} · ${formatPrice(data.totalPrice)}`,
		...orderLink(data.orderId),
	};
}

function toOrderUpdatedNotification(data: unknown): AdminNotification | null {
	const fields = {
		orderId: 'integer',
		email: 'string',
		previousTotalPrice: 'number',
		totalPrice: 'number',
	} as const;
	if (!hasFields(data, fields)) return null;
	return {
		id: `${ORDER_UPDATED_EVENT}-${data.orderId}`,
		title: `주문 수정 #${data.orderId}`,
		description: `${data.email} · ${formatPrice(data.previousTotalPrice)} → ${formatPrice(data.totalPrice)}`,
		...orderLink(data.orderId),
	};
}

function toOrderCanceledNotification(data: unknown): AdminNotification | null {
	if (!hasFields(data, { orderId: 'integer', email: 'string', totalPrice: 'number' })) return null;
	return {
		id: `${ORDER_CANCELED_EVENT}-${data.orderId}`,
		title: `주문 취소 #${data.orderId}`,
		description: `${data.email} · ${formatPrice(data.totalPrice)} 취소`,
		...orderLink(data.orderId),
	};
}

function toShipmentsMergedNotification(data: unknown): AdminNotification | null {
	const fields = { cutoffDate: 'string', orderCount: 'integer', shipmentCount: 'integer' } as const;
	if (!hasFields(data, fields)) return null;
	return {
		id: `${SHIPMENTS_MERGED_EVENT}-${data.cutoffDate}`,
		title: '배송 집계 완료',
		description: `${formatMonthDay(data.cutoffDate)} 마감 · 주문 ${formatCount(data.orderCount)} → 배송 ${formatCount(data.shipmentCount)}`,
		href: '/admin/orders',
		linkLabel: '주문 · 배송 보기',
	};
}

// 이벤트 이름별로 받은 데이터를 화면 알림으로 바꾼다. 알림 종류를 늘릴 때는 여기에 한 줄씩 추가한다
export const ADMIN_NOTIFICATION_EVENTS: Record<
	string,
	(data: unknown) => AdminNotification | null
> = {
	[ORDER_CREATED_EVENT]: toOrderCreatedNotification,
	[ORDER_UPDATED_EVENT]: toOrderUpdatedNotification,
	[ORDER_CANCELED_EVENT]: toOrderCanceledNotification,
	[SHIPMENTS_MERGED_EVENT]: toShipmentsMergedNotification,
};

export function parseNotificationData(raw: string): unknown {
	try {
		return JSON.parse(raw);
	} catch {
		return null;
	}
}
