'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';

// 주문 내역 조회 화면에 있을 때는 같은 화면으로 가는 링크라 보여 주지 않는다
export function OrderHistoryLink() {
	const pathname = usePathname();
	if (pathname === '/orders') return null;

	return (
		<nav className='justify-self-end text-body-medium'>
			<Link href='/orders' className='text-text-secondary hover:text-text-primary'>
				주문 내역 조회
			</Link>
		</nav>
	);
}
