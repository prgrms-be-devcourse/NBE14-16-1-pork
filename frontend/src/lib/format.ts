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

export function formatMonthDayTime(dateTime: string) {
	return `${dateTime.slice(5, 10)} ${dateTime.slice(11, 16)}`;
}

export function formatKoreanMonthDayTime(dateTime: string) {
	return `${formatMonthDay(formatDate(dateTime))} ${dateTime.slice(11, 16)}`;
}
