'use client';

import { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { LoaderCircleIcon, RadioIcon, WifiOffIcon, XIcon } from 'lucide-react';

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
// 서버는 30분마다 연결을 새로 맺게 하므로, 잠깐 끊겼다 바로 붙는 경우에는 상태를 바꿔 보여주지 않는다
const RECONNECTING_NOTICE_DELAY_MS = 5000;

type ConnectionStatus = 'connecting' | 'connected' | 'reconnecting' | 'disconnected';

const CONNECTION_STATUS_LABELS: Record<ConnectionStatus, string> = {
	connecting: '실시간 알림 연결 중',
	connected: '실시간 알림 연결됨',
	reconnecting: '실시간 알림 다시 연결 중',
	disconnected: '실시간 알림 끊김',
};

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

function ConnectionStatusNotice({
	status,
	onReconnect,
}: {
	status: ConnectionStatus;
	onReconnect: () => void;
}) {
	const isWaiting = status === 'connecting' || status === 'reconnecting';
	const Icon =
		status === 'connected' ? RadioIcon : status === 'disconnected' ? WifiOffIcon : LoaderCircleIcon;

	return (
		<div className='flex flex-wrap items-center gap-xs text-caption text-text-inverse'>
			<p role='status' className='flex items-center gap-2xs'>
				<Icon
					aria-hidden='true'
					className={isWaiting ? 'size-4 animate-spin motion-reduce:animate-none' : 'size-4'}
				/>
				{CONNECTION_STATUS_LABELS[status]}
			</p>
			{status === 'disconnected' && (
				<button
					type='button'
					onClick={onReconnect}
					className='rounded-sm underline underline-offset-2 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-text-inverse'>
					다시 연결
				</button>
			)}
		</div>
	);
}

// 관리자 화면 어디에 있든 주문·배송 실시간 알림을 받아 오른쪽 아래에 띄우고, 연결 상태를 사이드바에 보여준다
export function AdminNotifier() {
	const [notifications, setNotifications] = useState<AdminNotification[]>([]);
	const [status, setStatus] = useState<ConnectionStatus>('connecting');
	// 브라우저가 다시 연결을 포기했을 때 [다시 연결]을 누르면 값을 바꿔 새로 연결한다
	const [connectionAttempt, setConnectionAttempt] = useState(0);

	useEffect(() => {
		// 연결이 잠깐 끊기면 EventSource가 스스로 다시 연결한다
		const eventSource = new EventSource(ADMIN_NOTIFICATION_STREAM_URL);
		let reconnectingTimer: ReturnType<typeof setTimeout> | undefined;

		function handleOpen() {
			clearTimeout(reconnectingTimer);
			reconnectingTimer = undefined;
			setStatus('connected');
		}

		function handleError() {
			// 서버 오류 응답 등으로 브라우저가 다시 연결하지 않으면 CLOSED가 된다
			if (eventSource.readyState === EventSource.CLOSED) {
				clearTimeout(reconnectingTimer);
				setStatus('disconnected');
				return;
			}
			// 재연결 시도마다 error가 다시 오므로, 처음 끊긴 시점부터 잰 타이머를 그대로 둔다
			if (reconnectingTimer !== undefined) return;
			reconnectingTimer = setTimeout(() => setStatus('reconnecting'), RECONNECTING_NOTICE_DELAY_MS);
		}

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
		eventSource.addEventListener('open', handleOpen);
		eventSource.addEventListener('error', handleError);
		eventNames.forEach((name) => eventSource.addEventListener(name, handleEvent));
		return () => {
			clearTimeout(reconnectingTimer);
			eventSource.removeEventListener('open', handleOpen);
			eventSource.removeEventListener('error', handleError);
			eventNames.forEach((name) => eventSource.removeEventListener(name, handleEvent));
			eventSource.close();
		};
	}, [connectionAttempt]);

	// 알림마다 타이머가 이 함수에 의존하므로, 새 알림이 와도 다른 알림의 타이머가 다시 시작되지 않게 고정한다
	const dismiss = useCallback((id: string) => {
		setNotifications((prev) => prev.filter((notification) => notification.id !== id));
	}, []);

	function reconnect() {
		setStatus('connecting');
		setConnectionAttempt((attempt) => attempt + 1);
	}

	return (
		<>
			<ConnectionStatusNotice status={status} onReconnect={reconnect} />
			<section
				aria-label='실시간 알림'
				className='pointer-events-none fixed right-md bottom-md z-60 w-[min(360px,calc(100vw-2*var(--spacing-md)))]'>
				<ol aria-live='polite' className='flex flex-col gap-sm'>
					{notifications.map((notification) => (
						<NotificationItem
							key={notification.id}
							notification={notification}
							onDismiss={dismiss}
						/>
					))}
				</ol>
			</section>
		</>
	);
}
