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
