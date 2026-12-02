'use server';

import { refresh } from 'next/cache';

import { APIError } from '@/lib/api';
import { cancelOrder, updateOrder, type OrderUpdateRequest } from '@/lib/orders';

const ORDER_STATE_CHANGED_CODES = [40902, 40903, 40904];

export type OrderActionResult = { errorMessage: string | null };

export async function cancelOrderAction(orderId: number): Promise<OrderActionResult> {
	if (!Number.isInteger(orderId) || orderId <= 0) {
		return { errorMessage: '잘못된 요청입니다.' };
	}

	try {
		await cancelOrder(orderId);
	} catch (error) {
		if (!(error instanceof APIError)) throw error;
		if (error.code !== null && ORDER_STATE_CHANGED_CODES.includes(error.code)) refresh();
		return { errorMessage: error.message };
	}

	refresh();
	return { errorMessage: null };
}

export async function updateOrderAction(
	orderId: number,
	request: OrderUpdateRequest
): Promise<OrderActionResult> {
	if (!Number.isInteger(orderId) || orderId <= 0) {
		return { errorMessage: '잘못된 요청입니다.' };
	}
	if (request.items.length === 0) {
		return { errorMessage: '주문할 상품을 1개 이상 담아 주세요.' };
	}

	try {
		await updateOrder(orderId, request);
	} catch (error) {
		if (!(error instanceof APIError)) throw error;
		return { errorMessage: error.message };
	}

	return { errorMessage: null };
}
