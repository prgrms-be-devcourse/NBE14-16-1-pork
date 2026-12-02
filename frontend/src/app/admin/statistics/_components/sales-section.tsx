import {
	getSalesStatistics,
	type SalesStatistics,
	type StatisticsQuery,
} from '@/lib/admin-statistics';
import { formatCount, formatPrice } from '@/lib/format';

const CARD_CLASS = 'rounded-lg border border-border-default bg-bg-surface p-lg';

function SalesSummary({ sales }: { sales: SalesStatistics }) {
	const cards = [
		{ label: '총 매출', value: formatPrice(sales.totalSales) },
		{ label: '총 주문 건수', value: formatCount(sales.totalOrders) },
		{ label: '평균 주문 금액', value: formatPrice(sales.averageOrderAmount) },
	];

	return (
		<dl className='grid grid-cols-1 gap-md sm:grid-cols-3'>
			{cards.map(({ label, value }) => (
				<div key={label} className={CARD_CLASS}>
					<dt className='text-body-small text-text-secondary'>{label}</dt>
					<dd className='mt-xs break-all text-heading-h2 tabular-nums'>{value}</dd>
				</div>
			))}
		</dl>
	);
}

function SalesChart({
	sales,
	period,
}: {
	sales: SalesStatistics;
	period: StatisticsQuery['period'];
}) {
	const { items } = sales;
	const maximum = Math.max(1, ...items.map((item) => item.sales));
	const unit = period === 'DAILY' ? '일별' : '월별';

	return (
		<section className={CARD_CLASS} aria-labelledby='sales-chart-heading'>
			<div className='flex flex-wrap items-center justify-between gap-xs'>
				<h2 id='sales-chart-heading' className='text-heading-h3'>
					매출 추이
				</h2>
				<span className='text-body-small text-text-secondary'>{unit} · 원</span>
			</div>

			{sales.totalOrders === 0 && (
				<p className='mt-md rounded-md bg-bg-muted p-md text-body-medium text-text-secondary'>
					조회 기간 내 유효 주문이 없습니다.
				</p>
			)}

			<div className='mt-lg flex items-start gap-xs'>
				<div
					aria-hidden='true'
					className='flex h-40 shrink-0 flex-col justify-between text-caption text-text-secondary tabular-nums'>
					<span>{formatPrice(sales.totalSales === 0 ? 0 : maximum)}</span>
					<span>0원</span>
				</div>

				<div
					role='region'
					aria-label='기간별 매출 차트'
					tabIndex={0}
					className='min-w-0 flex-1 overflow-x-auto focus-visible:outline-2 focus-visible:outline-ring'>
					<div
						className='grid gap-xs'
						style={{
							gridTemplateColumns: `repeat(${Math.max(1, items.length)}, minmax(88px, 1fr))`,
						}}>
						{items.map((item) => (
							<div key={item.period} className='min-w-0 text-center'>
								<div
									className='flex h-40 items-end justify-center border-b border-divider bg-bg-subtle px-xs'
									title={`${item.period}: ${formatPrice(item.sales)}, ${formatCount(item.orderCount)}`}>
									<div
										className='w-full max-w-12 rounded-t-sm bg-bg-neutral-strong'
										style={{ height: `${(item.sales / maximum) * 100}%` }}
										aria-hidden='true'
									/>
								</div>
								<p className='mt-2xs whitespace-nowrap text-caption tabular-nums'>{item.period}</p>
							</div>
						))}
					</div>
				</div>
			</div>

			{period === 'DAILY' && items.length > 31 && (
				<p className='mt-sm text-caption text-text-secondary'>
					조회 기간이 길다면 월별 집계로 전환하여 매출 추이를 비교할 수 있습니다.
				</p>
			)}
			<details className='mt-lg border-t border-divider pt-md'>
				<summary className='cursor-pointer text-body-medium-strong'>기간별 상세 수치 보기</summary>

				<div className='mt-sm overflow-x-auto'>
					<table className='w-full text-body-medium tabular-nums'>
						<caption className='sr-only'>{unit} 매출 및 주문 건수</caption>
						<thead className='bg-bg-subtle'>
							<tr>
								<th scope='col' className='p-xs text-left'>
									기간
								</th>
								<th scope='col' className='p-xs text-right'>
									매출
								</th>
								<th scope='col' className='p-xs text-right'>
									주문 건수
								</th>
							</tr>
						</thead>
						<tbody>
							{items.map((item) => (
								<tr key={item.period} className='border-b border-divider'>
									<td className='whitespace-nowrap p-xs'>{item.period}</td>
									<td className='whitespace-nowrap p-xs text-right'>{formatPrice(item.sales)}</td>
									<td className='whitespace-nowrap p-xs text-right'>
										{formatCount(item.orderCount)}
									</td>
								</tr>
							))}
						</tbody>
					</table>
				</div>
			</details>
		</section>
	);
}

export async function SalesSection({ query }: { query: StatisticsQuery }) {
	const sales = await getSalesStatistics(query);

	return (
		<>
			<SalesSummary sales={sales} />
			<SalesChart sales={sales} period={query.period} />
		</>
	);
}

export function SalesSkeleton() {
	return (
		<div role='status' aria-label='매출 통계를 불러오는 중' className='flex flex-col gap-md'>
			<div className='grid grid-cols-1 gap-md sm:grid-cols-3'>
				{['총 매출', '총 주문 건수', '평균 주문 금액'].map((label) => (
					<div key={label} className={CARD_CLASS}>
						<p className='text-body-small text-text-secondary'>{label}</p>
						<div className='mt-xs h-8 w-24 animate-pulse rounded-sm bg-bg-placeholder motion-reduce:animate-none' />
					</div>
				))}
			</div>

			<div className={CARD_CLASS}>
				<p className='text-heading-h3'>매출 추이</p>
				<div className='mt-md h-44 animate-pulse rounded-md bg-bg-placeholder motion-reduce:animate-none' />
			</div>
		</div>
	);
}
