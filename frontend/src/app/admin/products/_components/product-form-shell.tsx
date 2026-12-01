import Link from 'next/link';

// 상품 등록·수정 화면 공통 틀: 목록으로 돌아가는 링크, 제목, 폼 카드
export function ProductFormShell({
	title,
	children,
}: {
	title: string;
	children: React.ReactNode;
}) {
	return (
		<div className='flex max-w-[720px] flex-col gap-lg'>
			<div className='flex flex-col gap-sm'>
				<Link
					href='/admin/products'
					className='w-fit text-body-medium text-text-primary underline-offset-4 hover:underline focus-visible:outline-2 focus-visible:outline-offset-2'>
					<span aria-hidden='true'>← </span>상품 목록으로
				</Link>
				<h1 className='text-heading-h2'>{title}</h1>
			</div>
			<section
				aria-label={title}
				className='rounded-lg border border-border-default bg-bg-surface px-2xl py-2xl'>
				{children}
			</section>
		</div>
	);
}

export function ProductFormSkeleton() {
	return (
		<div aria-busy='true' aria-label='상품 정보를 불러오는 중' className='flex flex-col gap-lg'>
			<div className='size-[140px] rounded-md bg-bg-placeholder' />
			{Array.from({ length: 2 }, (_, index) => (
				<div key={index} className='flex flex-col gap-xs'>
					<div className='h-4 w-16 rounded-sm bg-bg-placeholder' />
					<div className='h-(--size-control-md) rounded-md bg-bg-placeholder' />
				</div>
			))}
			<div className='h-32 rounded-md bg-bg-placeholder' />
		</div>
	);
}
