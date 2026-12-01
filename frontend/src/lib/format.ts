// 금액은 원(KRW) 정수로 오므로 천 단위 쉼표와 "원"을 붙인다. 예) 5000 → "5,000원"
export function formatPrice(price: number) {
	return `${price.toLocaleString('ko-KR')}원`;
}
