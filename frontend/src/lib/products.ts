import { api } from '@/lib/api';

// 백엔드 ProductResponse와 같은 모양 (GET /api/v1/products)
export type Product = {
	productId: number;
	name: string;
	price: number;
	description: string | null;
	imageUrl: string | null;
};

export function getProducts() {
	return api<Product[]>('/products');
}

// 판매 중인 상품 하나. 없거나 삭제된 상품이면 40401
export function getProduct(productId: number) {
	return api<Product>(`/products/${productId}`);
}
