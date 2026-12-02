import { formatMonthDay } from '@/lib/format';

const KST = 'Asia/Seoul';
export const CUTOFF_HOUR = 14;

const dateFormatter = new Intl.DateTimeFormat('en-CA', {
	timeZone: KST,
	year: 'numeric',
	month: '2-digit',
	day: '2-digit',
});

const hourFormatter = new Intl.DateTimeFormat('en-US', {
	timeZone: KST,
	hour: 'numeric',
	hourCycle: 'h23',
});

const weekdayFormatter = new Intl.DateTimeFormat('ko-KR', { timeZone: 'UTC', weekday: 'short' });

export function getKstToday(now = new Date()) {
	return dateFormatter.format(now);
}

export function addDays(date: string, days: number) {
	const next = new Date(`${date}T00:00:00Z`);
	next.setUTCDate(next.getUTCDate() + days);
	return next.toISOString().slice(0, 10);
}

export function getNextCutoffDate(now = new Date()) {
	const today = getKstToday(now);
	return Number(hourFormatter.format(now)) < CUTOFF_HOUR ? today : addDays(today, 1);
}

// 배송이 시작되는 날: 오늘이면 "오늘", 아니면 "12월 3일(목)"
export function formatShipDay(cutoffDate: string, now = new Date()) {
	if (cutoffDate === getKstToday(now)) return '오늘';
	return formatMonthDayWeekday(cutoffDate);
}

// 예) "2026-12-01" → "12월 1일(화)"
export function formatMonthDayWeekday(date: string) {
	const weekday = weekdayFormatter.format(new Date(`${date}T00:00:00Z`));
	return `${formatMonthDay(date)}(${weekday})`;
}

export function formatCutoff(date: string) {
	const weekday = weekdayFormatter.format(new Date(`${date}T00:00:00Z`));
	return `${formatMonthDay(date)} (${weekday}) ${CUTOFF_HOUR}:00`;
}
