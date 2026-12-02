import { API_BASE_URL } from '@/lib/env';
import { formatPrice } from '@/lib/format';

// 관리자 실시간 알림(SSE) 구독 주소. 공통 응답 형식({code, message, content}) 없이 이벤트가 이어서 온다
export const ADMIN_NOTIFICATION_STREAM_URL = `${API_BASE_URL}/api/v1/admin/notifications/stream`;

export const ORDER_CREATED_EVENT = 'order-created';

// 화면에 띄울 알림 한 건
export type AdminNotification = {
	id: string;
	title: string;
	description: string;
	href: string;
	linkLabel: string;
};

type OrderCreatedData = {
	orderId: number;
	email: string;
	totalPrice: number;
	createdAt: string;
};

// 서버가 보낸 데이터의 모양이 달라도 화면이 깨지지 않도록 먼저 확인한다
function isOrderCreatedData(data: unknown): data is OrderCreatedData {
	if (typeof data !== 'object' || data === null) return false;
	const { orderId, email, totalPrice, createdAt } = data as Record<string, unknown>;
	return (
		Number.isInteger(orderId) &&
		typeof email === 'string' &&
		typeof totalPrice === 'number' &&
		typeof createdAt === 'string'
	);
}

function toOrderCreatedNotification(data: unknown): AdminNotification | null {
	if (!isOrderCreatedData(data)) return null;
	return {
		id: `${ORDER_CREATED_EVENT}-${data.orderId}`,
		title: `새 주문 #${data.orderId}`,
		description: `${data.email} · ${formatPrice(data.totalPrice)}`,
		href: `/admin/orders?orderId=${data.orderId}`,
		linkLabel: '주문 보기',
	};
}

// 이벤트 이름별로 받은 데이터를 화면 알림으로 바꾼다. 알림 종류를 늘릴 때는 여기에 한 줄씩 추가한다
export const ADMIN_NOTIFICATION_EVENTS: Record<
	string,
	(data: unknown) => AdminNotification | null
> = {
	[ORDER_CREATED_EVENT]: toOrderCreatedNotification,
};

export function parseNotificationData(raw: string): unknown {
	try {
		return JSON.parse(raw);
	} catch {
		return null;
	}
}
