import Image from 'next/image';
import Link from 'next/link';

import { Button } from '@/components/ui/button';
import { getAdminProducts, type AdminProduct } from '@/lib/admin-products';
import { formatDate, formatPrice } from '@/lib/format';

import { DeleteProductButton } from './delete-product-button';

const SKELETON_COUNT = 4;
const THUMBNAIL_SIZE = 48;

const HEAD_CELL_CLASS = 'px-sm py-sm text-left text-body-medium font-regular text-text-secondary';
const CELL_CLASS = 'px-sm py-sm text-body-medium';

// 피그마 표의 열 너비. 상품명 열이 남는 너비를 모두 쓴다
function TableColumns() {
	return (
		<colgroup>
			<col className='w-[80px]' />
			<col />
			<col className='w-[120px]' />
			<col className='w-[110px]' />
			<col className='w-[140px]' />
			<col className='w-[170px]' />
		</colgroup>
	);
}

function TableHead() {
	return (
		<thead className='border-b border-border-subtle bg-bg-subtle'>
			<tr>
				<th scope='col' className={HEAD_CELL_CLASS}>
					이미지
				</th>
				<th scope='col' className={HEAD_CELL_CLASS}>
					상품명
				</th>
				<th scope='col' className={HEAD_CELL_CLASS}>
					가격
				</th>
				<th scope='col' className={HEAD_CELL_CLASS}>
					상태
				</th>
				<th scope='col' className={HEAD_CELL_CLASS}>
					등록일
				</th>
				<th scope='col' className={HEAD_CELL_CLASS}>
					관리
				</th>
			</tr>
		</thead>
	);
}

function StatusBadge({ isDeleted }: { isDeleted: boolean }) {
	if (isDeleted) {
		return (
			<span className='inline-flex items-center rounded-full border border-dashed border-border-disabled px-2.5 py-0.5 text-label-badge text-text-secondary'>
				삭제됨
			</span>
		);
	}
	return (
		<span className='inline-flex items-center rounded-full bg-bg-inverse px-2.5 py-0.5 text-label-badge text-text-inverse'>
			판매 중
		</span>
	);
}

function AdminProductRow({ product }: { product: AdminProduct }) {
	const { productId, name, price, imageUrl, isDeleted, createdAt } = product;

	return (
		<tr className='border-b border-border-subtle last:border-b-0'>
			<td className={CELL_CLASS}>
				{imageUrl ? (
					// 관리자가 입력한 외부 이미지 주소를 그대로 보여주므로 최적화(remotePatterns)를 쓰지 않는다
					<Image
						src={imageUrl}
						alt={name}
						width={THUMBNAIL_SIZE}
						height={THUMBNAIL_SIZE}
						unoptimized
						className='size-12 rounded-sm object-cover'
					/>
				) : (
					<div aria-hidden='true' className='size-12 rounded-sm bg-bg-placeholder' />
				)}
			</td>
			<td className={CELL_CLASS}>
				<p className={isDeleted ? 'truncate text-text-secondary line-through' : 'truncate'}>
					{name}
				</p>
			</td>
			<td className={`${CELL_CLASS} tabular-nums`}>{formatPrice(price)}</td>
			<td className={CELL_CLASS}>
				<StatusBadge isDeleted={isDeleted} />
			</td>
			<td className={`${CELL_CLASS} tabular-nums`}>{formatDate(createdAt)}</td>
			<td className={CELL_CLASS}>
				{isDeleted ? (
					// 삭제된 상품은 수정(40901)·삭제(40401)가 모두 안 되므로 버튼을 끈다
					<div className='flex gap-xs'>
						<Button type='button' variant='outline' size='sm' disabled>
							수정
						</Button>
						<Button type='button' variant='destructive' size='sm' disabled>
							삭제
						</Button>
					</div>
				) : (
					<div className='flex flex-wrap gap-xs'>
						<Button asChild variant='outline' size='sm'>
							<Link href={`/admin/products/${productId}/edit`} aria-label={`${name} 수정`}>
								수정
							</Link>
						</Button>
						<DeleteProductButton productId={productId} name={name} />
					</div>
				)}
			</td>
		</tr>
	);
}

// 요청마다 최신 상품(삭제된 상품 포함)을 가져온다. 페이지에서 <Suspense>로 감싸 스트리밍한다
export async function AdminProductTable() {
	const products = await getAdminProducts();

	if (products.length === 0) {
		return (
			<p className='py-3xl text-center text-body-medium text-text-secondary'>
				등록된 상품이 없습니다.
			</p>
		);
	}

	return (
		<table className='w-full table-fixed'>
			<caption className='sr-only'>상품 목록</caption>
			<TableColumns />
			<TableHead />
			<tbody>
				{products.map((product) => (
					<AdminProductRow key={product.productId} product={product} />
				))}
			</tbody>
		</table>
	);
}

export function AdminProductTableSkeleton() {
	return (
		<table className='w-full table-fixed' aria-busy='true'>
			<caption className='sr-only'>상품 목록을 불러오는 중</caption>
			<TableColumns />
			<TableHead />
			<tbody>
				{Array.from({ length: SKELETON_COUNT }, (_, index) => (
					<tr key={index} className='border-b border-border-subtle last:border-b-0'>
						<td className={CELL_CLASS}>
							<div className='size-12 rounded-sm bg-bg-placeholder' />
						</td>
						<td className={CELL_CLASS}>
							<div className='h-4 w-40 rounded-sm bg-bg-placeholder' />
						</td>
						<td className={CELL_CLASS}>
							<div className='h-4 w-14 rounded-sm bg-bg-placeholder' />
						</td>
						<td className={CELL_CLASS}>
							<div className='h-5 w-14 rounded-full bg-bg-placeholder' />
						</td>
						<td className={CELL_CLASS}>
							<div className='h-4 w-20 rounded-sm bg-bg-placeholder' />
						</td>
						<td className={CELL_CLASS}>
							<div className='h-(--size-control-sm) w-[116px] rounded-md bg-bg-placeholder' />
						</td>
					</tr>
				))}
			</tbody>
		</table>
	);
}
