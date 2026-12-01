'use server';

import { APIError } from '@/lib/api';
import { createOrder, type OrderCreateRequest } from '@/lib/orders';

export type CreateOrderResult =
	{ orderId: number; errorMessage: null } | { orderId: null; errorMessage: string };

export async function createOrderAction(request: OrderCreateRequest): Promise<CreateOrderResult> {
	if (request.items.length === 0) {
		return { orderId: null, errorMessage: '주문할 상품을 [추가]해 주세요.' };
	}

	try {
		const { orderId } = await createOrder(request);
		return { orderId, errorMessage: null };
	} catch (error) {
		if (!(error instanceof APIError)) throw error;
		return { orderId: null, errorMessage: error.message };
	}
}
