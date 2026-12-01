import { api } from '@/lib/api';
import type { Product } from '@/lib/products';

// 백엔드 AdminProductResponse와 같은 모양 (GET /api/v1/admin/products). 삭제된 상품도 함께 온다
export type AdminProduct = {
	productId: number;
	name: string;
	price: number;
	description: string | null;
	imageUrl: string | null;
	isDeleted: boolean;
	createdAt: string;
	updatedAt: string;
};

// 백엔드 ProductCreateRequest·ProductUpdateRequest와 같은 모양
export type ProductRequest = {
	name: string;
	price: number;
	description: string | null;
	imageUrl: string | null;
};

export function getAdminProducts() {
	return api<AdminProduct[]>('/admin/products');
}

export function createAdminProduct(request: ProductRequest) {
	return api<Product>('/admin/products', { method: 'POST', body: JSON.stringify(request) });
}

// 전체 교체: 보내지 않은 값은 비워진다. 삭제된 상품이면 40901
export function updateAdminProduct(productId: number, request: ProductRequest) {
	return api<Product>(`/admin/products/${productId}`, {
		method: 'PUT',
		body: JSON.stringify(request),
	});
}

// 소프트 삭제: 고객 화면에서는 사라지고, 기존 주문 기록은 남는다
export function deleteAdminProduct(productId: number) {
	return api<null>(`/admin/products/${productId}`, { method: 'DELETE' });
}
