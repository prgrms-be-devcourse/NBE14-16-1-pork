import { Suspense } from 'react';

import { AdminNav, AdminNavFallback } from './_components/admin-nav';
import { AdminNotifier } from './_components/admin-notifier';

export default function AdminLayout({ children }: LayoutProps<'/admin'>) {
	return (
		<div className='flex min-h-full flex-1 flex-col md:flex-row'>
			<aside className='flex shrink-0 flex-col gap-sm bg-bg-inverse px-md py-md text-text-inverse md:w-(--size-sidebar) md:gap-lg md:py-xl'>
				<span className='text-heading-h3'>
					<span translate='no'>Grids &amp; Circles</span> 관리자
				</span>
				<nav aria-label='관리자 메뉴'>
					<Suspense fallback={<AdminNavFallback />}>
						<AdminNav />
					</Suspense>
				</nav>
				<AdminNotifier />
			</aside>
			<main className='min-w-0 flex-1 px-md py-lg md:px-2xl md:py-2xl'>{children}</main>
		</div>
	);
}
