'use server';

import { refresh } from 'next/cache';

import { APIError } from '@/lib/api';
import { cancelOrder } from '@/lib/orders';

const ORDER_STATE_CHANGED_CODES = [40902, 40903, 40904];

export type CancelOrderResult = { errorMessage: string | null };

export async function cancelOrderAction(orderId: number): Promise<CancelOrderResult> {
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
