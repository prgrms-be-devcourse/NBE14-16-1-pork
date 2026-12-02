import { api } from '@/lib/api';

export type OrderCreateRequest = {
	email: string;
	address: string;
	postcode: string;
	items: { productId: number; quantity: number }[];
};

export type OrderCreateResponse = {
	orderId: number;
	totalPrice: number;
	cutoffDate: string;
};

export type OrderStatus = 'PENDING' | 'CONFIRMED' | 'CANCELED';

export type OrderHistory = {
	orderId: number;
	createdAt: string;
	representativeProductName: string;
	otherItemCount: number;
	address: string;
	totalPrice: number;
	status: OrderStatus;
	cutoffDate: string;
};

export type Order = {
	orderId: number;
	email: string;
	address: string;
	postcode: string;
	totalPrice: number;
	cutoffDate: string;
	items: { productId: number; productName: string; quantity: number; unitPrice: number }[];
};

export function createOrder(request: OrderCreateRequest) {
	return api<OrderCreateResponse>('/orders', { method: 'POST', body: JSON.stringify(request) });
}

export function getOrder(orderId: number) {
	return api<Order>(`/orders/${orderId}`);
}

export function getOrders(email: string) {
	return api<OrderHistory[]>(`/orders?${new URLSearchParams({ email })}`);
}

export function cancelOrder(orderId: number) {
	return api<null>(`/orders/${orderId}`, { method: 'PATCH' });
}

export type OrderUpdateRequest = Omit<OrderCreateRequest, 'email'>;

export function updateOrder(orderId: number, request: OrderUpdateRequest) {
	return api<Order>(`/orders/${orderId}`, { method: 'PUT', body: JSON.stringify(request) });
}
