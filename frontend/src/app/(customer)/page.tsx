import { Suspense } from 'react';
import Image from 'next/image';

import { getProducts } from '@/lib/products';

import { OrderForm } from './_components/order-form';
import { ProductList, ProductListSkeleton } from './_components/product-list';
import { ProductListErrorBoundary } from './_components/product-list-error-boundary';

// 고객 메인 페이지 (/): Hero, 왼쪽 원두 진열, 오른쪽 주문 패널
export default function CustomerHomePage() {
	return (
		<>
			<Hero />
			<div className='mx-auto w-full max-w-(--size-screen) px-md py-2xl pb-4xl lg:px-xl lg:py-4xl'>
				<ProductListErrorBoundary>
					<Suspense fallback={<ShopLayout list={<ProductListSkeleton />} />}>
						<Shop />
					</Suspense>
				</ProductListErrorBoundary>
			</div>
		</>
	);
}

// 상품은 한 번만 받아 진열 그리드와 주문 패널이 함께 쓴다
async function Shop() {
	const products = await getProducts();
	return (
		<ShopLayout
			list={<ProductList products={products} />}
			panel={<OrderForm products={products} />}
		/>
	);
}

function ShopLayout({ list, panel }: { list: React.ReactNode; panel?: React.ReactNode }) {
	return (
		<div className='grid grid-cols-1 items-start gap-4xl lg:grid-cols-[minmax(0,1fr)_var(--size-order-panel)]'>
			<section aria-labelledby='product-list-title'>
				<div className='mb-xl flex flex-col gap-2xs'>
					<p className='text-body-small font-bold tracking-widest'>BEST COFFEE</p>
					<h2 id='product-list-title' className='text-body-large text-text-secondary'>
						Grids &amp; Circles가 자신 있게 고른 원두예요
					</h2>
				</div>
				{list}
			</section>
			{panel}
		</div>
	);
}

function Hero() {
	return (
		<section aria-labelledby='hero-title' className='relative overflow-hidden bg-bg-inverse'>
			<Image
				src='/images/hero-roasting.webp'
				alt=''
				width={1400}
				height={933}
				priority
				className='h-(--size-hero) w-full object-cover object-[70%_50%] lg:object-[60%_50%]'
			/>
			{/* 글자가 읽히도록 모바일은 아래쪽, 데스크톱은 왼쪽만 어둡게 한다 */}
			<div className='absolute inset-0 bg-linear-to-t from-bg-inverse/85 via-bg-inverse/55 to-bg-inverse/10 lg:bg-linear-to-r lg:from-bg-inverse/80 lg:via-bg-inverse/45 lg:via-40% lg:to-transparent lg:to-70%' />
			<div className='absolute inset-0 flex items-end pb-xl lg:items-center lg:pb-0'>
				<div className='mx-auto flex w-full max-w-(--size-screen) flex-col gap-md px-md text-text-inverse lg:px-xl'>
					<h1 id='hero-title' className='text-heading-h2 lg:text-display'>
						산지마다 다른 맛,
						<br />네 가지 싱글 오리진
					</h1>
					<p className='max-w-136 text-body-large text-text-inverse/90 lg:text-body-xlarge'>
						콜롬비아, 브라질, 에티오피아 농장에서 온 원두를 다른 원두와 섞지 않고 그대로 담았어요.
						산뜻한 산미부터 고소한 단맛까지, 오늘 마실 한 잔을 골라 보세요.
					</p>
				</div>
			</div>
		</section>
	);
}
