import { Suspense } from 'react';

import { AdminNav, AdminNavFallback } from './_components/admin-nav';

export default function AdminLayout({ children }: LayoutProps<'/admin'>) {
	return (
		<div className='flex min-h-full flex-1'>
			<aside className='flex w-(--size-sidebar) shrink-0 flex-col gap-lg bg-bg-inverse px-md py-xl text-text-inverse'>
				<span className='text-heading-h3'>
					<span translate='no'>Grids &amp; Circles</span> 관리자
				</span>
				<nav aria-label='관리자 메뉴'>
					<Suspense fallback={<AdminNavFallback />}>
						<AdminNav />
					</Suspense>
				</nav>
			</aside>
			<main className='flex-1 px-2xl py-2xl'>{children}</main>
		</div>
	);
}
