'use client';

import { Suspense } from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';

// 주문 내역 조회 화면에 있을 때는 같은 화면으로 가는 링크라 보여 주지 않는다.
// 현재 주소는 요청이 와야 알 수 있어 Suspense로 감싸고, 그 전까지는 링크를 그대로 보여 준다
export function OrderHistoryLink() {
	return (
		<Suspense fallback={<OrderHistoryNav />}>
			<OrderHistoryLinkByPath />
		</Suspense>
	);
}

function OrderHistoryLinkByPath() {
	const pathname = usePathname();
	if (pathname === '/orders') return null;
	return <OrderHistoryNav />;
}

function OrderHistoryNav() {
	return (
		<nav className='justify-self-end text-body-medium'>
			<Link href='/orders' className='text-text-secondary hover:text-text-primary'>
				주문 내역 조회
			</Link>
		</nav>
	);
}
