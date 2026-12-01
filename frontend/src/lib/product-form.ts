import type { ProductRequest } from '@/lib/admin-products';

// 관리자 상품 등록·수정 폼의 입력값. 입력칸 그대로 문자열로 다룬다
export type ProductFormValues = {
	name: string;
	price: string;
	description: string;
	imageUrl: string;
};

export type ProductFormErrors = Partial<Record<keyof ProductFormValues, string>>;

// 화면에 보이는 입력칸 순서. 오류가 있으면 이 순서로 첫 칸에 초점을 옮긴다
export const PRODUCT_FORM_FIELD_ORDER = ['imageUrl', 'name', 'price', 'description'] as const;

// 백엔드 Product 엔티티의 길이 제한과 같다
export const MAX_NAME_LENGTH = 100;
export const MAX_DESCRIPTION_LENGTH = 1000;
export const MAX_IMAGE_URL_LENGTH = 500;
// 백엔드 가격 타입(Integer)의 최댓값
const MAX_PRICE = 2_147_483_647;

const PRICE_PATTERN = /^\d+$/;
const IMAGE_URL_PATTERN = /^https?:\/\/\S+$/;

export const EMPTY_PRODUCT_FORM: ProductFormValues = {
	name: '',
	price: '',
	description: '',
	imageUrl: '',
};

// 서버 함수는 브라우저 밖에서도 호출될 수 있으므로, 받은 값의 모양부터 확인한다
export function isProductFormValues(value: unknown): value is ProductFormValues {
	if (typeof value !== 'object' || value === null) return false;
	return (['name', 'price', 'description', 'imageUrl'] as const).every(
		(key) => typeof (value as Record<string, unknown>)[key] === 'string'
	);
}

// 이미지 미리보기·저장에 쓸 수 있는 주소인지 (next/image는 http(s) 주소만 그린다)
export function isImageUrl(imageUrl: string) {
	return IMAGE_URL_PATTERN.test(imageUrl);
}

// 천 단위 쉼표를 넣어 입력해도 된다. 예) "8,000" → "8000"
function normalizePrice(price: string) {
	return price.trim().replaceAll(',', '');
}

// 문구는 백엔드 검증 메시지와 맞춘다 (40001 INVALID_REQUEST, 40004 INVALID_PRICE)
export function validateProductForm(values: ProductFormValues): ProductFormErrors {
	const errors: ProductFormErrors = {};
	const name = values.name.trim();
	const price = normalizePrice(values.price);
	const imageUrl = values.imageUrl.trim();

	if (name === '') errors.name = '상품명을 입력해 주세요.';
	else if (name.length > MAX_NAME_LENGTH) {
		errors.name = `상품명은 ${MAX_NAME_LENGTH}자 이하로 입력해 주세요.`;
	}

	if (price === '') errors.price = '상품 가격을 입력해 주세요.';
	else if (!PRICE_PATTERN.test(price)) errors.price = '가격은 숫자만 입력해 주세요.';
	else if (Number(price) <= 0) errors.price = '상품 가격은 0보다 커야 합니다.';
	else if (Number(price) > MAX_PRICE) errors.price = '가격이 너무 큽니다.';

	if (values.description.trim().length > MAX_DESCRIPTION_LENGTH) {
		errors.description = `상품 설명은 ${MAX_DESCRIPTION_LENGTH}자 이하로 입력해 주세요.`;
	}

	if (imageUrl.length > MAX_IMAGE_URL_LENGTH) {
		errors.imageUrl = `이미지 주소는 ${MAX_IMAGE_URL_LENGTH}자 이하로 입력해 주세요.`;
	} else if (imageUrl !== '' && !isImageUrl(imageUrl)) {
		errors.imageUrl = '이미지 주소는 http:// 또는 https://로 시작해야 합니다.';
	}

	return errors;
}

export function hasProductFormErrors(errors: ProductFormErrors) {
	return Object.keys(errors).length > 0;
}

// 수정 API(PUT)는 전체 교체라, 비운 설명·이미지는 null로 보내 지운다
export function toProductRequest(values: ProductFormValues): ProductRequest {
	const description = values.description.trim();
	const imageUrl = values.imageUrl.trim();
	return {
		name: values.name.trim(),
		price: Number(normalizePrice(values.price)),
		description: description === '' ? null : description,
		imageUrl: imageUrl === '' ? null : imageUrl,
	};
}
