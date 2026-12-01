'use server';

import { refresh } from 'next/cache';

import { deleteAdminProduct } from '@/lib/admin-products';
import { APIError } from '@/lib/api';

// 이미 삭제됐거나 없는 상품 (P-005)
const PRODUCT_NOT_FOUND_CODE = 40401;

export type DeleteProductResult = { errorMessage: string | null };

// 서버 함수는 오류 메시지가 운영 빌드에서 가려지므로, 백엔드 오류는 던지지 않고 메시지로 돌려준다
export async function deleteProductAction(productId: number): Promise<DeleteProductResult> {
	if (!Number.isInteger(productId) || productId <= 0) {
		return { errorMessage: '잘못된 요청입니다.' };
	}

	try {
		await deleteAdminProduct(productId);
	} catch (error) {
		if (!(error instanceof APIError)) throw error;
		// 다른 창에서 먼저 삭제한 경우: 목록을 최신 상태로 다시 그린다
		if (error.code === PRODUCT_NOT_FOUND_CODE) refresh();
		return { errorMessage: error.message };
	}

	refresh();
	return { errorMessage: null };
}
