import Image from 'next/image';
import Link from 'next/link';

import { CartProvider } from '@/lib/cart';

const GITHUB_URL = 'https://github.com/prgrms-be-devcourse/NBE14-16-1-pork';

// 고객 페이지 공통 레이아웃: (customer) 라우트 그룹은 URL에 나타나지 않으므로 고객 화면은 "/"부터 시작한다
export default function CustomerLayout({ children }: LayoutProps<'/'>) {
	return (
		// 모바일 주문 하단 바가 있는 화면은 바 높이만큼 아래를 비워 푸터가 가리지 않게 한다
		<div className='flex min-h-full flex-1 flex-col bg-bg-surface has-data-order-bar:pb-[calc(68px+env(safe-area-inset-bottom))] lg:has-data-order-bar:pb-0'>
			<header className='sticky top-0 z-20 border-b border-divider bg-bg-surface/95 backdrop-blur-sm'>
				{/* 모바일은 로고 왼쪽·메뉴 오른쪽, 데스크톱은 로고를 가운데에 둔다 */}
				<div className='mx-auto flex h-15 w-full max-w-(--size-screen) items-center justify-between px-md lg:grid lg:h-20 lg:grid-cols-[1fr_auto_1fr] lg:px-xl'>
					<Link href='/' aria-label='Grids & Circles 처음으로' className='lg:col-start-2'>
						{/* 로고는 글자까지 도형으로 바꾼 SVG라 최적화 없이 그대로 쓴다 */}
						<Image
							src='/brand/logo-horizontal.svg'
							alt='Grids & Circles'
							width={285}
							height={38}
							unoptimized
							priority
							className='h-5.5 w-auto lg:h-7.5'
						/>
					</Link>
					<nav className='justify-self-end text-body-medium'>
						<Link href='/orders' className='text-text-secondary hover:text-text-primary'>
							주문 내역 조회
						</Link>
					</nav>
				</div>
			</header>
			<main className='flex-1'>
				<CartProvider storageKey='gc-cart'>{children}</CartProvider>
			</main>
			<footer className='border-t border-divider'>
				<div className='mx-auto flex w-full max-w-(--size-screen) flex-col gap-sm px-md py-3xl lg:px-xl'>
					<Image
						src='/brand/logo-horizontal.svg'
						alt='Grids & Circles'
						width={285}
						height={38}
						unoptimized
						className='h-6 w-auto self-start'
					/>
					<p className='text-body-small text-text-secondary'>
						{/* 데스크톱은 한 문장씩 한 줄, 좁은 화면에서는 이어서 흐르게 */}
						<span className='lg:block'>
							회원가입 없이 커피 원두를 주문하고, 관리자가 상품과 주문, 배송을 관리하는 웹
							서비스예요.
						</span>{' '}
						<span className='lg:block'>
							매일 오후 2시까지의 주문을 모아 보내고, 같은 이메일과 주소의 주문은 한 상자로 묶어요.
						</span>
					</p>
					<a
						href={GITHUB_URL}
						aria-label='GitHub 저장소'
						className='inline-flex items-center gap-1.5 self-start py-1.5 text-body-small font-medium text-text-placeholder hover:text-text-primary'>
						<GithubIcon />
						GitHub
					</a>
				</div>
			</footer>
		</div>
	);
}

// lucide-react에는 브랜드 아이콘이 없어 GitHub 로고를 직접 그린다
function GithubIcon() {
	return (
		<svg width='18' height='18' viewBox='0 0 24 24' fill='currentColor' aria-hidden='true'>
			<path d='M12 .5a11.5 11.5 0 0 0-3.64 22.41c.58.1.79-.25.79-.56v-2c-3.2.7-3.87-1.36-3.87-1.36-.53-1.33-1.28-1.69-1.28-1.69-1.05-.71.08-.7.08-.7 1.16.08 1.77 1.19 1.77 1.19 1.03 1.77 2.71 1.26 3.37.96.1-.75.4-1.26.73-1.55-2.55-.29-5.24-1.28-5.24-5.68 0-1.25.45-2.28 1.18-3.08-.12-.29-.51-1.46.11-3.04 0 0 .97-.31 3.17 1.18a11 11 0 0 1 5.77 0c2.2-1.49 3.17-1.18 3.17-1.18.62 1.58.23 2.75.11 3.04.74.8 1.18 1.83 1.18 3.08 0 4.41-2.7 5.38-5.26 5.67.41.36.78 1.06.78 2.14v3.17c0 .31.21.67.8.56A11.5 11.5 0 0 0 12 .5z' />
		</svg>
	);
}
