'use server';

import { refresh } from 'next/cache';
import { redirect } from 'next/navigation';

import {
	createAdminProduct,
	deleteAdminProduct,
	updateAdminProduct,
	type ProductRequest,
} from '@/lib/admin-products';
import { APIError } from '@/lib/api';
import {
	hasProductFormErrors,
	isProductFormValues,
	toProductRequest,
	validateProductForm,
	type ProductFormErrors,
} from '@/lib/product-form';

// 이미 삭제됐거나 없는 상품 (P-005)
const PRODUCT_NOT_FOUND_CODE = 40401;
const INVALID_REQUEST_MESSAGE = '잘못된 요청입니다.';
const PRODUCTS_PATH = '/admin/products';

export type DeleteProductResult = { errorMessage: string | null };

export type ProductFormResult = {
	errorMessage: string | null;
	fieldErrors: ProductFormErrors;
};

function isProductId(productId: unknown): productId is number {
	return typeof productId === 'number' && Number.isInteger(productId) && productId > 0;
}

// 입력값을 다시 검사한 뒤 저장한다. 성공하면 상품 목록으로 이동하고, 실패하면 이유를 돌려준다
async function saveProduct(
	values: unknown,
	save: (request: ProductRequest) => Promise<unknown>
): Promise<ProductFormResult> {
	if (!isProductFormValues(values)) {
		return { errorMessage: INVALID_REQUEST_MESSAGE, fieldErrors: {} };
	}
	const fieldErrors = validateProductForm(values);
	if (hasProductFormErrors(fieldErrors)) return { errorMessage: null, fieldErrors };

	try {
		await save(toProductRequest(values));
	} catch (error) {
		if (!(error instanceof APIError)) throw error;
		return { errorMessage: error.message, fieldErrors: {} };
	}

	// redirect는 오류를 던져 이동하므로 try 밖에서 부른다
	redirect(PRODUCTS_PATH);
}

export async function createProductAction(values: unknown): Promise<ProductFormResult> {
	return saveProduct(values, createAdminProduct);
}

export async function updateProductAction(
	productId: unknown,
	values: unknown
): Promise<ProductFormResult> {
	if (!isProductId(productId)) {
		return { errorMessage: INVALID_REQUEST_MESSAGE, fieldErrors: {} };
	}
	return saveProduct(values, (request) => updateAdminProduct(productId, request));
}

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
