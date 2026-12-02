'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';

import { cn } from '@/lib/utils';

const ADMIN_MENUS = [
	{ href: '/admin/products', label: '상품 관리' },
	{ href: '/admin/orders', label: '주문 · 배송' },
	{ href: '/admin/statistics', label: '통계' },
] as const;

function isActive(pathname: string | null, href: string) {
	return pathname !== null && (pathname === href || pathname.startsWith(`${href}/`));
}

function AdminMenuList({ pathname }: { pathname: string | null }) {
	return (
		<ul className='flex gap-2xs md:flex-col'>
			{ADMIN_MENUS.map(({ href, label }) => {
				const active = isActive(pathname, href);
				return (
					<li key={href}>
						<Link
							href={href}
							aria-current={active ? 'page' : undefined}
							className={cn(
								'flex items-center rounded-md p-sm text-body-large leading-[18px] transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-text-inverse motion-reduce:transition-none',
								active
									? 'bg-bg-surface font-bold text-text-primary'
									: 'text-text-inverse hover:bg-bg-neutral-strong'
							)}>
							{label}
						</Link>
					</li>
				);
			})}
		</ul>
	);
}

export function AdminNav() {
	const pathname = usePathname();
	return <AdminMenuList pathname={pathname} />;
}

export function AdminNavFallback() {
	return <AdminMenuList pathname={null} />;
}
