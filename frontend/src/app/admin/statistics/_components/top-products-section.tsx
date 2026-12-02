import { getTopProducts, type StatisticsQuery } from '@/lib/admin-statistics';

const CARD_CLASS = 'rounded-lg border border-border-default bg-bg-surface p-lg';

export async function TopProductsSection({ query }: { query: StatisticsQuery }) {
	const products = await getTopProducts(query);
	const maximum = Math.max(1, ...products.map((product) => product.totalQuantity));

	return (
		<section className={CARD_CLASS} aria-labelledby='top-products-heading'>
			<h2 id='top-products-heading' className='text-heading-h3'>
				인기 원두 TOP 3
			</h2>
			<p className='mt-2xs text-body-small text-text-secondary'>
				조회 기간 내 유효 주문의 상품별 판매 수량 기준
			</p>

			{products.length === 0 ? (
				<p className='mt-md rounded-md bg-bg-muted p-md text-body-medium text-text-secondary'>
					조회 기간 내 판매된 상품이 없습니다.
				</p>
			) : (
				<ol className='mt-lg flex flex-col gap-lg'>
					{products.map((product, index) => (
						<li key={product.productId} className='flex items-start gap-sm'>
							<span
								aria-label={`${index + 1}위`}
								className='flex size-7 shrink-0 items-center justify-center rounded-full bg-bg-inverse text-label-badge text-text-inverse'>
								{index + 1}
							</span>
							<div className='min-w-0 flex-1'>
								<div className='flex items-start justify-between gap-sm'>
									<span className='min-w-0 flex-1 wrap-anywhere text-body-medium-strong'>
										{product.productName}
									</span>
									<span className='shrink-0 text-body-medium-strong tabular-nums'>
										{product.totalQuantity.toLocaleString('ko-KR')}개
									</span>
								</div>
								<div
									aria-hidden='true'
									className='mt-xs h-3 overflow-hidden rounded-full bg-bg-placeholder'>
									<div
										className='h-full rounded-full bg-bg-neutral-strong'
										style={{ width: `${(product.totalQuantity / maximum) * 100}%` }}
									/>
								</div>
							</div>
						</li>
					))}
				</ol>
			)}

			<p className='mt-lg text-caption text-text-secondary'>
				취소 주문은 제외하며, 논리 삭제된 상품의 기존 유효 판매 이력은 포함합니다.
			</p>
		</section>
	);
}

export function TopProductsSkeleton() {
	return (
		<div role='status' aria-label='인기 원두 통계를 불러오는 중' className={CARD_CLASS}>
			<p className='text-heading-h3'>인기 원두 TOP 3</p>
			<div className='mt-lg flex flex-col gap-lg'>
				{[1, 2, 3].map((rank) => (
					<div
						key={rank}
						className='h-10 animate-pulse rounded-md bg-bg-placeholder motion-reduce:animate-none'
					/>
				))}
			</div>
		</div>
	);
}
