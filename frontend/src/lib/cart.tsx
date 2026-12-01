'use client';

import { createContext, use, useCallback, useMemo, useState } from 'react';

// 고객 화면에서 주문서에 담은 상품. 상품 목록이 담고, 주문서가 읽는다
export type CartItem = {
	productId: number;
	name: string;
	price: number;
	quantity: number;
};

type CartContextValue = {
	items: CartItem[];
	// 이미 담긴 상품이면 수량을 더한다
	addItem: (item: CartItem) => void;
	removeItem: (productId: number) => void;
};

const CartContext = createContext<CartContextValue | null>(null);

export function CartProvider({ children }: { children: React.ReactNode }) {
	const [items, setItems] = useState<CartItem[]>([]);

	const addItem = useCallback((item: CartItem) => {
		setItems((prev) => {
			const isInCart = prev.some(({ productId }) => productId === item.productId);
			if (!isInCart) return [...prev, item];
			return prev.map((cartItem) =>
				cartItem.productId === item.productId
					? { ...cartItem, quantity: cartItem.quantity + item.quantity }
					: cartItem
			);
		});
	}, []);

	const removeItem = useCallback((productId: number) => {
		setItems((prev) => prev.filter((cartItem) => cartItem.productId !== productId));
	}, []);

	const value = useMemo(() => ({ items, addItem, removeItem }), [items, addItem, removeItem]);

	return <CartContext value={value}>{children}</CartContext>;
}

export function useCart() {
	const context = use(CartContext);
	if (context === null) {
		throw new Error('useCart는 CartProvider 안에서만 사용할 수 있습니다.');
	}
	return context;
}
