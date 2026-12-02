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
	// 이미 담긴 상품이면 수량을 더하고, 상품명·가격은 방금 담은 최신 값으로 바꾼다
	addItem: (item: CartItem) => void;
	changeQuantity: (productId: number, quantity: number) => void;
	removeItem: (productId: number) => void;
	clearItems: () => void;
};

const CartContext = createContext<CartContextValue | null>(null);

export function CartProvider({
	initialItems = [],
	children,
}: {
	initialItems?: CartItem[];
	children: React.ReactNode;
}) {
	const [items, setItems] = useState(initialItems);

	const addItem = useCallback((item: CartItem) => {
		setItems((prev) => {
			const isInCart = prev.some(({ productId }) => productId === item.productId);
			if (!isInCart) return [...prev, item];
			// 주문 금액은 백엔드가 주문 시점의 상품 가격으로 계산하므로, 주문서도 최신 가격을 보여준다
			return prev.map((cartItem) =>
				cartItem.productId === item.productId
					? { ...item, quantity: cartItem.quantity + item.quantity }
					: cartItem
			);
		});
	}, []);

	const changeQuantity = useCallback((productId: number, quantity: number) => {
		setItems((prev) =>
			prev.map((cartItem) =>
				cartItem.productId === productId ? { ...cartItem, quantity } : cartItem
			)
		);
	}, []);

	const removeItem = useCallback((productId: number) => {
		setItems((prev) => prev.filter((cartItem) => cartItem.productId !== productId));
	}, []);

	const clearItems = useCallback(() => setItems([]), []);

	const value = useMemo(
		() => ({ items, addItem, changeQuantity, removeItem, clearItems }),
		[items, addItem, changeQuantity, removeItem, clearItems]
	);

	return <CartContext value={value}>{children}</CartContext>;
}

export function useCart() {
	const context = use(CartContext);
	if (context === null) {
		throw new Error('useCart는 CartProvider 안에서만 사용할 수 있습니다.');
	}
	return context;
}
