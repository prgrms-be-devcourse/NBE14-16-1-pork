// 금액은 원(KRW) 정수로 오므로 천 단위 쉼표와 "원"을 붙인다. 예) 5000 → "5,000원"
export function formatPrice(price: number) {
	return `${price.toLocaleString('ko-KR')}원`;
}

export function formatMonthDay(date: string) {
	const [, month, day] = date.split('-').map(Number);
	return `${month}월 ${day}일`;
}

// 백엔드 시각은 한국 시간 기준 ISO 문자열이므로 앞의 날짜 부분만 쓴다. 예) "2026-11-26T13:30:00+09:00" → "2026-11-26"
export function formatDate(dateTime: string) {
	return dateTime.slice(0, 10);
}

export function formatCount(count: number) {
	return `${count.toLocaleString('ko-KR')}건`;
}

export function formatFullDate(date: string) {
	const [year, month, day] = date.split('-').map(Number);
	return `${year}년 ${month}월 ${day}일`;
}

export function formatTime(hour: number, minute: number) {
	const period = hour < 12 ? '오전' : '오후';
	const displayHour = hour % 12 === 0 ? 12 : hour % 12;
	return minute === 0 ? `${period} ${displayHour}시` : `${period} ${displayHour}시 ${minute}분`;
}

export function formatFullDateTime(dateTime: string) {
	const [hour, minute] = dateTime.slice(11, 16).split(':').map(Number);
	return `${formatFullDate(dateTime.slice(0, 10))} ${formatTime(hour, minute)}`;
}

export function formatMonthDayTime(dateTime: string) {
	return `${dateTime.slice(5, 10)} ${dateTime.slice(11, 16)}`;
}

// 고객 화면용 시각. 예) "2026-12-01T14:38:00+09:00" → "오후 2시 38분"
export function formatKoreanTime(dateTime: string) {
	const [hour, minute] = dateTime.slice(11, 16).split(':').map(Number);
	return formatTime(hour, minute);
}

// 고객 화면용 날짜·시각. 예) "2026-12-01T14:38:00+09:00" → "12월 1일 오후 2시 38분"
export function formatKoreanMonthDayTime(dateTime: string) {
	const [hour, minute] = dateTime.slice(11, 16).split(':').map(Number);
	return `${formatMonthDay(formatDate(dateTime))} ${formatTime(hour, minute)}`;
}
