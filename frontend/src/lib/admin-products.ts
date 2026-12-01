import { api } from '@/lib/api';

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

export function getAdminProducts() {
	return api<AdminProduct[]>('/admin/products');
}

// 소프트 삭제: 고객 화면에서는 사라지고, 기존 주문 기록은 남는다
export function deleteAdminProduct(productId: number) {
	return api<null>(`/admin/products/${productId}`, { method: 'DELETE' });
}
