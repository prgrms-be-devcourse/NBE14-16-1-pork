import { api } from '@/lib/api';

export const ORDER_STATUSES = ['PENDING', 'CONFIRMED', 'CANCELED'] as const;

export type OrderStatus = (typeof ORDER_STATUSES)[number];

export const ORDER_STATUS_LABELS: Record<OrderStatus, string> = {
	PENDING: '주문 접수',
	CONFIRMED: '배송 완료',
	CANCELED: '취소',
};

export type AdminOrder = {
	orderId: number;
	createdAt: string;
	email: string;
	items: { productName: string; quantity: number }[];
	totalPrice: number;
	address: string;
	postcode: string;
	status: OrderStatus;
	shipmentId: number | null;
};

export type AdminOrderDetail = {
	orderId: number;
	email: string;
	address: string;
	postcode: string;
	status: OrderStatus;
	totalPrice: number;
	shipmentId: number | null;
	cutoffDate: string;
	items: { productId: number; productName: string; quantity: number; unitPrice: number }[];
	createdAt: string;
	updatedAt: string;
};

export type AdminOrderPage = {
	orders: AdminOrder[];
	page: number;
	size: number;
	totalElements: number;
	totalPages: number;
};

export type AdminOrderSearch = {
	page: number;
	keyword?: string;
	status?: OrderStatus;
	startDate?: string;
	endDate?: string;
};

export type SearchCondition = Partial<Omit<AdminOrderSearch, 'page'>>;

export type SearchParams = Record<string, string | string[] | undefined>;

export const PAGE_SIZE = 10;
const INT_MAX = 2147483647;
const MAX_PAGE = Math.floor(INT_MAX / PAGE_SIZE);
const MAX_KEYWORD_LENGTH = 100;
const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;

function firstValue(value: string | string[] | undefined) {
	return Array.isArray(value) ? value[0] : value;
}

function parsePage(value: string | undefined) {
	const page = Number(value);
	return Number.isInteger(page) && page >= 1 && page <= MAX_PAGE ? page : 1;
}

function parseStatus(value: string | undefined) {
	return ORDER_STATUSES.find((status) => status === value);
}

function isValidDate(value: string | undefined): value is string {
	if (value === undefined || !DATE_PATTERN.test(value)) return false;
	const date = new Date(`${value}T00:00:00Z`);
	return !Number.isNaN(date.getTime()) && date.toISOString().startsWith(value);
}

export function parseAdminOrderSearch(params: SearchParams): AdminOrderSearch {
	const keyword = firstValue(params.keyword)?.trim().slice(0, MAX_KEYWORD_LENGTH) || undefined;
	const startDate = firstValue(params.startDate);
	const endDate = firstValue(params.endDate);
	const validRange = isValidDate(startDate) && isValidDate(endDate) && startDate <= endDate;

	return {
		page: parsePage(firstValue(params.page)),
		keyword,
		status: parseStatus(firstValue(params.status)),
		startDate: validRange ? startDate : undefined,
		endDate: validRange ? endDate : undefined,
	};
}

export function parseOrderId(params: SearchParams) {
	const orderId = Number(firstValue(params.orderId));
	return Number.isInteger(orderId) && orderId >= 1 && orderId <= INT_MAX ? orderId : null;
}

export function hasSearchCondition(search: AdminOrderSearch) {
	return Boolean(search.keyword || search.status || search.startDate || search.endDate);
}

export function toSearchQuery(search: AdminOrderSearch) {
	const query = new URLSearchParams();
	if (search.page > 1) query.set('page', String(search.page));
	if (search.keyword) query.set('keyword', search.keyword);
	if (search.status) query.set('status', search.status);
	if (search.startDate) query.set('startDate', search.startDate);
	if (search.endDate) query.set('endDate', search.endDate);
	return query.toString();
}

export function getAdminOrders(search: AdminOrderSearch) {
	const query = new URLSearchParams(toSearchQuery(search));
	query.set('page', String(search.page));
	return api<AdminOrderPage>(`/admin/orders?${query}`);
}

export function getAdminOrder(orderId: number) {
	return api<AdminOrderDetail>(`/admin/orders/${orderId}`);
}

export async function countAdminOrders(status: OrderStatus) {
	const { totalElements } = await getAdminOrders({ page: 1, status });
	return totalElements;
}
