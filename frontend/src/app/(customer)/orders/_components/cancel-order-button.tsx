'use client';

import { useState, useTransition } from 'react';
import { AlertDialog } from 'radix-ui';

import { Button } from '@/components/ui/button';

import { cancelOrderAction } from '../actions';

type CancelOrderButtonProps = {
	orderId: number;
	// 확인 창과 스크린리더에 "12월 2일 11:50 Columbia Nariño"처럼 어떤 주문인지 알려준다
	orderLabel: string;
};

// 브라우저 기본 확인 창 대신 화면 톤에 맞춘 확인 창으로 한 번 더 묻는다
export function CancelOrderButton({ orderId, orderLabel }: CancelOrderButtonProps) {
	const [isOpen, setIsOpen] = useState(false);
	const [isPending, startTransition] = useTransition();
	const [errorMessage, setErrorMessage] = useState<string | null>(null);

	function handleConfirm(event: React.MouseEvent) {
		// 취소가 끝날 때까지 창을 열어 두고 진행 상태를 보여준다
		event.preventDefault();
		setErrorMessage(null);
		startTransition(async () => {
			const result = await cancelOrderAction(orderId);
			setErrorMessage(result.errorMessage);
			if (result.errorMessage === null) setIsOpen(false);
		});
	}

	return (
		<AlertDialog.Root open={isOpen} onOpenChange={(open) => !isPending && setIsOpen(open)}>
			<AlertDialog.Trigger asChild>
				<Button
					type='button'
					variant='ghost'
					size='sm'
					className='rounded-full px-md text-text-secondary'
					aria-label={`${orderLabel} 주문 취소`}>
					주문 취소
				</Button>
			</AlertDialog.Trigger>
			<AlertDialog.Portal>
				<AlertDialog.Overlay className='fixed inset-0 z-50 bg-bg-inverse/45 data-[state=open]:animate-in data-[state=open]:fade-in-0' />
				<AlertDialog.Content className='fixed top-1/2 left-1/2 z-50 flex w-[calc(100%-32px)] max-w-96 -translate-x-1/2 -translate-y-1/2 flex-col gap-lg rounded-xl bg-bg-surface p-xl data-[state=open]:animate-in data-[state=open]:fade-in-0 data-[state=open]:zoom-in-95'>
					<div className='flex flex-col gap-xs'>
						<AlertDialog.Title className='text-heading-h3'>주문을 취소할까요?</AlertDialog.Title>
						{/* 주문 이름이 문장 중간에서 끊기지 않도록 한 줄로 따로 둔다 */}
						<AlertDialog.Description asChild>
							<div className='flex flex-col gap-2xs text-body-medium text-text-secondary'>
								<span className='font-medium text-text-primary'>{orderLabel}</span>
								<span>취소한 주문은 되돌릴 수 없어요.</span>
							</div>
						</AlertDialog.Description>
					</div>
					{errorMessage && (
						<p role='alert' className='text-body-small text-text-danger'>
							{errorMessage}
						</p>
					)}
					{/* 되돌릴 수 없는 동작은 색 대신 문구로 분명히 하고, 무게는 안전한 "주문 유지"에 둔다(창이 열리면 여기에 초점) */}
					<div className='flex justify-end gap-xs'>
						<AlertDialog.Action asChild>
							<Button
								type='button'
								variant='ghost'
								size='sm'
								className='rounded-full px-md text-text-secondary'
								disabled={isPending}
								onClick={handleConfirm}>
								{isPending ? '취소하는 중…' : '주문 취소하기'}
							</Button>
						</AlertDialog.Action>
						<AlertDialog.Cancel asChild>
							<Button type='button' size='sm' className='rounded-full px-md' disabled={isPending}>
								주문 유지
							</Button>
						</AlertDialog.Cancel>
					</div>
				</AlertDialog.Content>
			</AlertDialog.Portal>
		</AlertDialog.Root>
	);
}
