import Link from 'next/link';

import { Button } from '@/components/ui/button';

// 없는 상품이거나 삭제된 상품의 수정 화면 주소로 들어온 경우
export default function AdminProductEditNotFound() {
	return (
		<div className='flex flex-col items-center gap-md py-3xl text-center'>
			<h1 className='text-heading-h3'>상품을 찾을 수 없습니다</h1>
			<p className='text-body-medium text-text-secondary'>
				삭제되었거나 존재하지 않는 상품입니다. 삭제된 상품은 수정할 수 없습니다.
			</p>
			<Button asChild variant='outline'>
				<Link href='/admin/products'>상품 목록으로</Link>
			</Button>
		</div>
	);
}
