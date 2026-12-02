'use client';

import {
	createContext,
	use,
	useEffect,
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
};

const OrderSearchNavigationContext = createContext<OrderSearchNavigation | null>(null);

export function OrderSearchNavigationProvider({
	search,
	children,
}: {
	search: AdminOrderSearch;
	children: ReactNode;
}) {
	const router = useRouter();
	const pathname = usePathname();
	const [isPending, startTransition] = useTransition();
	const [resetCount, setResetCount] = useState(0);
	const latestSearchRef = useRef(search);
	const pendingKeywordRef = useRef<string | null>(null);
	const timerRef = useRef<ReturnType<typeof setTimeout>>(undefined);

	useEffect(() => {
		if (!isPending) latestSearchRef.current = search;
	}, [search, isPending]);

	useEffect(() => () => clearTimeout(timerRef.current), []);

	function navigate(next: AdminOrderSearch, { replace = false }: NavigateOptions = {}) {
		clearTimeout(timerRef.current);
		pendingKeywordRef.current = null;
		latestSearchRef.current = next;
		const query = toSearchQuery(next);
		const href = query ? `${pathname}?${query}` : pathname;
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
