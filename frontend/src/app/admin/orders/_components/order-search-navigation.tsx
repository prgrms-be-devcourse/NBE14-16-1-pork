'use client';

import {
	createContext,
	use,
	useEffect,
	useOptimistic,
	useRef,
	useState,
	useTransition,
	type ReactNode,
} from 'react';
import { usePathname, useRouter } from 'next/navigation';

import { toSearchQuery, type AdminOrderSearch, type SearchCondition } from '@/lib/admin-orders';
import { cn } from '@/lib/utils';

const KEYWORD_DEBOUNCE_MS = 300;

type NavigateOptions = { replace?: boolean };

type OrderSearchNavigation = {
	search: AdminOrderSearch;
	isPending: boolean;
	resetCount: number;
	navigate: (next: AdminOrderSearch, options?: NavigateOptions) => void;
	updateCondition: (changes: SearchCondition, options?: NavigateOptions) => void;
	scheduleKeyword: (keyword: string) => void;
	submitKeyword: (keyword: string) => void;
	resetConditions: () => void;
	selectedOrderId: number | null;
	openOrder: (orderId: number | null) => void;
};

const OrderSearchNavigationContext = createContext<OrderSearchNavigation | null>(null);

export function OrderSearchNavigationProvider({
	search,
	orderId,
	children,
}: {
	search: AdminOrderSearch;
	orderId: number | null;
	children: ReactNode;
}) {
	const router = useRouter();
	const pathname = usePathname();
	const [isPending, startTransition] = useTransition();
	const [, startOrderTransition] = useTransition();
	const [selectedOrderId, setSelectedOrderId] = useOptimistic(orderId);
	const [resetCount, setResetCount] = useState(0);
	const latestSearchRef = useRef(search);
	const pendingKeywordRef = useRef<string | null>(null);
	const timerRef = useRef<ReturnType<typeof setTimeout>>(undefined);

	useEffect(() => {
		if (!isPending) latestSearchRef.current = search;
	}, [search, isPending]);

	useEffect(() => () => clearTimeout(timerRef.current), []);

	function toHref(next: AdminOrderSearch, nextOrderId: number | null = null) {
		const query = new URLSearchParams(toSearchQuery(next));
		if (nextOrderId !== null) query.set('orderId', String(nextOrderId));
		const queryString = query.toString();
		return queryString ? `${pathname}?${queryString}` : pathname;
	}

	function navigate(next: AdminOrderSearch, { replace = false }: NavigateOptions = {}) {
		clearTimeout(timerRef.current);
		pendingKeywordRef.current = null;
		latestSearchRef.current = next;
		const href = toHref(next);
		startTransition(() =>
			replace ? router.replace(href, { scroll: false }) : router.push(href, { scroll: false })
		);
	}

	function updateCondition(changes: SearchCondition, options?: NavigateOptions) {
		const pendingKeyword = pendingKeywordRef.current;
		const keyword =
			pendingKeyword === null ? latestSearchRef.current.keyword : pendingKeyword || undefined;
		navigate({ ...latestSearchRef.current, keyword, ...changes, page: 1 }, options);
	}

	function submitKeyword(keyword: string) {
		updateCondition({ keyword: keyword.trim() || undefined }, { replace: true });
	}

	function scheduleKeyword(keyword: string) {
		clearTimeout(timerRef.current);
		pendingKeywordRef.current = keyword.trim();
		timerRef.current = setTimeout(() => submitKeyword(keyword), KEYWORD_DEBOUNCE_MS);
	}

	function resetConditions() {
		setResetCount((count) => count + 1);
		navigate({ page: 1 });
	}

	function openOrder(nextOrderId: number | null) {
		const href = toHref(latestSearchRef.current, nextOrderId);
		const opening = selectedOrderId === null && nextOrderId !== null;
		startOrderTransition(() => {
			setSelectedOrderId(nextOrderId);
			if (opening) router.push(href, { scroll: false });
			else router.replace(href, { scroll: false });
		});
	}

	return (
		<OrderSearchNavigationContext
			value={{
				search,
				isPending,
				resetCount,
				navigate,
				updateCondition,
				scheduleKeyword,
				submitKeyword,
				resetConditions,
				selectedOrderId,
				openOrder,
			}}>
			{children}
		</OrderSearchNavigationContext>
	);
}

export function useOrderSearchNavigation() {
	const navigation = use(OrderSearchNavigationContext);
	if (navigation === null) {
		throw new Error('useOrderSearchNavigation must be used inside OrderSearchNavigationProvider');
	}
	return navigation;
}

export function PendingArea({ children }: { children: ReactNode }) {
	const { isPending } = useOrderSearchNavigation();
	return (
		<div
			aria-busy={isPending}
			className={cn('transition-opacity motion-reduce:transition-none', isPending && 'opacity-50')}>
			{children}
		</div>
	);
}
