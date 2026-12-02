import { OrderDetailHeader } from './order-detail-header';

export function OrderDetailSkeleton({ orderId }: { orderId: number | null }) {
	return (
		<>
			<OrderDetailHeader orderId={orderId} />
			<div aria-busy='true' className='flex flex-col gap-2xl px-xl pt-2xl pb-2xl'>
				{[2, 4, 3].map((rows, section) => (
					<div key={section}>
						<div className='border-b border-border-subtle pb-xs'>
							<div className='h-6 w-24 rounded-sm bg-bg-placeholder' />
						</div>
						<div className='flex flex-col gap-sm pt-md'>
							{Array.from({ length: rows }, (_, row) => (
								<div key={row} className='h-5 w-full rounded-sm bg-bg-placeholder' />
							))}
						</div>
					</div>
				))}
			</div>
		</>
	);
}
