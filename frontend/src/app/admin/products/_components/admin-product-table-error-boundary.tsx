'use client';

import { catchError, type ErrorInfo } from 'next/error';

import { Button } from '@/components/ui/button';

// 서버 컴포넌트 오류 메시지는 운영 빌드에서 가려지므로 고정 문구를 보여준다
function AdminProductTableErrorFallback(_props: object, { retry }: ErrorInfo) {
	return (
		<div role='alert' className='flex flex-col items-center gap-md py-3xl text-center'>
			<p className='text-body-medium text-text-secondary'>
				상품 목록을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.
			</p>
			<Button type='button' variant='outline' onClick={() => retry()}>
				다시 시도
			</Button>
		</div>
	);
}

export const AdminProductTableErrorBoundary = catchError(AdminProductTableErrorFallback);
