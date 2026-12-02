'use client';

import { createContext, use, useCallback, useMemo, useState, useSyncExternalStore } from 'react';

// 고객 화면에서 주문에 담은 상품. 주문 패널의 원두 목록이 수량을 바꾸고, 주문서가 읽는다
export type CartItem = {
	productId: number;
	name: string;
	price: number;
	quantity: number;
};

type CartContextValue = {
	items: CartItem[];
	// 수량을 정한다. 0이면 빼고, 없던 상품이면 담고, 있던 상품이면 수량과 최신 상품명·가격으로 바꾼다
	setQuantity: (item: CartItem) => void;
	clearItems: () => void;
};

const CartContext = createContext<CartContextValue | null>(null);

export function CartProvider({
	initialItems = [],
	storageKey,
	children,
}: {
	initialItems?: CartItem[];
	// 주면 담은 원두를 sessionStorage에 저장해 새로고침해도 남긴다(탭을 닫으면 지워진다)
	storageKey?: string;
	children: React.ReactNode;
}) {
	const [memoryItems, setMemoryItems] = useState(initialItems);
	// 서버와 첫 화면에서는 빈 장바구니(null)를 쓰고, 화면이 뜬 뒤 저장된 값으로 바꾼다
	const storedJson = useSyncExternalStore(
		subscribeStorage,
		() => (storageKey ? readStoredJson(storageKey) : null),
		() => null
	);
	const storedItems = useMemo(() => parseItems(storedJson), [storedJson]);
	const items = storageKey ? storedItems : memoryItems;

	const updateItems = useCallback(
		(update: (prev: CartItem[]) => CartItem[]) => {
			if (!storageKey) {
				setMemoryItems(update);
				return;
			}
			writeStoredItems(storageKey, update(parseItems(readStoredJson(storageKey))));
		},
		[storageKey]
	);

	const setQuantity = useCallback(
		(item: CartItem) => {
			updateItems((prev) => {
				if (item.quantity <= 0) {
					return prev.filter(({ productId }) => productId !== item.productId);
				}
				const isInCart = prev.some(({ productId }) => productId === item.productId);
				if (!isInCart) return [...prev, item];
				// 주문 금액은 백엔드가 주문 시점의 상품 가격으로 계산하므로, 주문서도 최신 가격을 보여준다
				return prev.map((cartItem) => (cartItem.productId === item.productId ? item : cartItem));
			});
		},
		[updateItems]
	);

	const clearItems = useCallback(() => updateItems(() => []), [updateItems]);

	const value = useMemo(
		() => ({ items, setQuantity, clearItems }),
		[items, setQuantity, clearItems]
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

// sessionStorage는 바뀌어도 알림이 없어서, 이 파일에서 쓸 때마다 구독자에게 직접 알린다
const listeners = new Set<() => void>();

function subscribeStorage(listener: () => void) {
	listeners.add(listener);
	return () => listeners.delete(listener);
}

// 사생활 보호 모드 등에서는 저장소를 쓸 수 없으므로, 실패하면 빈 장바구니로 동작한다
function readStoredJson(key: string) {
	try {
		return sessionStorage.getItem(key) ?? '[]';
	} catch {
		return '[]';
	}
}

function writeStoredItems(key: string, items: CartItem[]) {
	try {
		sessionStorage.setItem(key, JSON.stringify(items));
	} catch {
		// 저장하지 못하면 이번 변경은 반영되지 않는다
	}
	listeners.forEach((listener) => listener());
}

function parseItems(json: string | null): CartItem[] {
	if (json === null) return [];
	try {
		const parsed: unknown = JSON.parse(json);
		return Array.isArray(parsed) ? parsed.filter(isCartItem) : [];
	} catch {
		return [];
	}
}

function isCartItem(value: unknown): value is CartItem {
	if (typeof value !== 'object' || value === null) return false;
	const item = value as Record<string, unknown>;
	return (
		Number.isInteger(item.productId) &&
		typeof item.name === 'string' &&
		Number.isInteger(item.price) &&
		Number.isInteger(item.quantity) &&
		(item.quantity as number) > 0
	);
}
