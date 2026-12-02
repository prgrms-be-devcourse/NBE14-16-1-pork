'use client';

import { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { XIcon } from 'lucide-react';

import { Button } from '@/components/ui/button';
import {
	ADMIN_NOTIFICATION_EVENTS,
	ADMIN_NOTIFICATION_STREAM_URL,
	parseNotificationData,
	type AdminNotification,
} from '@/lib/admin-notifications';

// 화면에 동시에 보여줄 알림 수. 넘치면 오래된 알림부터 닫는다
const MAX_VISIBLE_NOTIFICATIONS = 3;
// 알림이 자동으로 닫히기까지의 시간. 마우스를 올리거나 초점이 있는 동안에는 닫지 않는다
const AUTO_DISMISS_MS = 8000;

function NotificationItem({
	notification,
	onDismiss,
}: {
	notification: AdminNotification;
	onDismiss: (id: string) => void;
}) {
	const [isHovered, setIsHovered] = useState(false);
	const [isFocused, setIsFocused] = useState(false);
	const isPaused = isHovered || isFocused;

	useEffect(() => {
		if (isPaused) return;
		const timer = setTimeout(() => onDismiss(notification.id), AUTO_DISMISS_MS);
		return () => clearTimeout(timer);
	}, [isPaused, notification.id, onDismiss]);

	return (
		<li
			onMouseEnter={() => setIsHovered(true)}
			onMouseLeave={() => setIsHovered(false)}
			onFocus={() => setIsFocused(true)}
			onBlur={(event) => {
				if (!event.currentTarget.contains(event.relatedTarget)) setIsFocused(false);
			}}
			className='pointer-events-auto flex items-start gap-sm rounded-lg border border-border-default bg-bg-surface p-md shadow-md animate-in fade-in-0 slide-in-from-bottom-2 motion-reduce:animate-none'>
			<div className='flex min-w-0 flex-1 flex-col gap-2xs'>
				<p className='text-body-medium-strong text-text-primary'>{notification.title}</p>
				<p className='truncate text-body-small text-text-secondary'>{notification.description}</p>
				<Button asChild variant='outline' size='sm' className='mt-xs self-start'>
					<Link href={notification.href} onClick={() => onDismiss(notification.id)}>
						{notification.linkLabel}
					</Link>
				</Button>
			</div>
			<Button
				type='button'
				variant='ghost'
				size='icon-sm'
				aria-label={`${notification.title} 알림 닫기`}
				onClick={() => onDismiss(notification.id)}>
				<XIcon aria-hidden='true' />
			</Button>
		</li>
	);
}

// 관리자 화면 어디에 있든 새 주문 등 실시간 알림을 받아 오른쪽 아래에 띄운다
export function AdminNotifier() {
	const [notifications, setNotifications] = useState<AdminNotification[]>([]);

	useEffect(() => {
		// 연결이 끊기면 EventSource가 스스로 다시 연결한다
		const eventSource = new EventSource(ADMIN_NOTIFICATION_STREAM_URL);

		function handleEvent(event: MessageEvent<string>) {
			const toNotification = ADMIN_NOTIFICATION_EVENTS[event.type];
			const notification = toNotification?.(parseNotificationData(event.data));
			if (!notification) return;
			setNotifications((prev) =>
				[...prev.filter(({ id }) => id !== notification.id), notification].slice(
					-MAX_VISIBLE_NOTIFICATIONS
				)
			);
		}

		const eventNames = Object.keys(ADMIN_NOTIFICATION_EVENTS);
		eventNames.forEach((name) => eventSource.addEventListener(name, handleEvent));
		return () => {
			eventNames.forEach((name) => eventSource.removeEventListener(name, handleEvent));
			eventSource.close();
		};
	}, []);

	// 알림마다 타이머가 이 함수에 의존하므로, 새 알림이 와도 다른 알림의 타이머가 다시 시작되지 않게 고정한다
	const dismiss = useCallback((id: string) => {
		setNotifications((prev) => prev.filter((notification) => notification.id !== id));
	}, []);

	return (
		<section
			aria-label='실시간 알림'
			className='pointer-events-none fixed right-md bottom-md z-60 w-[min(360px,calc(100vw-2*var(--spacing-md)))]'>
			<ol aria-live='polite' className='flex flex-col gap-sm'>
				{notifications.map((notification) => (
					<NotificationItem key={notification.id} notification={notification} onDismiss={dismiss} />
				))}
			</ol>
		</section>
	);
}
