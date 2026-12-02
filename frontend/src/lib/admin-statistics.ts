import { api } from '@/lib/api';
import { addDays } from '@/lib/kst-date';

export const MAX_STATISTICS_DAYS = 366;

const DAY_MS = 86_400_000;
const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;

export type StatisticsPeriod = 'DAILY' | 'MONTHLY';

export type StatisticsQuery = {
	startDate: string;
	endDate: string;
	period: StatisticsPeriod;
};

export type StatisticsSearchParams = Record<string, string | string[] | undefined>;

export type SalesPeriodItem = {
	period: string;
	sales: number;
	orderCount: number;
};

export type SalesStatistics = {
	totalSales: number;
	totalOrders: number;
	averageOrderAmount: number;
	items: SalesPeriodItem[];
};

export type TopProduct = {
	productId: number;
	productName: string;
	totalQuantity: number;
};

export function getDefaultStatisticsQuery(today: string): StatisticsQuery {
	return {
		startDate: addDays(today, -6),
		endDate: today,
		period: 'DAILY',
	};
}

function isValidDate(value: string) {
	if (!DATE_PATTERN.test(value) || value.startsWith('0000-')) return false;

	const date = new Date(`${value}T00:00:00Z`);

	return Number.isFinite(date.getTime()) && date.toISOString().slice(0, 10) === value;
}

export function validateStatisticsRange(
	startDate: string,
	endDate: string,
	today: string
): string | null {
	if (!isValidDate(startDate) || !isValidDate(endDate)) {
		return '올바른 조회 날짜를 선택해 주세요.';
	}

	if (startDate > endDate) {
		return '시작일은 종료일보다 늦을 수 없습니다.';
	}

	if (endDate > today) {
		return '미래 날짜는 조회할 수 없습니다.';
	}

	const days =
		(Date.parse(`${endDate}T00:00:00Z`) - Date.parse(`${startDate}T00:00:00Z`)) / DAY_MS + 1;

	if (days > MAX_STATISTICS_DAYS) {
		return `조회 기간은 최대 ${MAX_STATISTICS_DAYS}일입니다.`;
	}

	return null;
}

export function parseStatisticsQuery(params: StatisticsSearchParams, today: string) {
	const defaults = getDefaultStatisticsQuery(today);

	if (
		params.startDate === undefined &&
		params.endDate === undefined &&
		params.period === undefined
	) {
		return { query: defaults, error: null };
	}

	if (
		typeof params.startDate !== 'string' ||
		typeof params.endDate !== 'string' ||
		(params.period !== undefined && params.period !== 'DAILY' && params.period !== 'MONTHLY')
	) {
		return { query: defaults, error: '올바른 조회 조건을 입력해 주세요.' };
	}

	const error = validateStatisticsRange(params.startDate, params.endDate, today);

	if (error) return { query: defaults, error };

	const query: StatisticsQuery = {
		startDate: params.startDate,
		endDate: params.endDate,
		period: params.period ?? 'DAILY',
	};

	return { query, error: null };
}

function assertSafeIntegers(values: number[]) {
	if (values.some((value) => !Number.isSafeInteger(value) || value < 0)) {
		throw new Error('통계 수치가 안전한 정수 범위를 벗어났습니다.');
	}
}

export async function getSalesStatistics(query: StatisticsQuery) {
	const params = new URLSearchParams({
		startDate: query.startDate,
		endDate: query.endDate,
		period: query.period,
	});

	const result = await api<SalesStatistics>(`/admin/statistics/sales?${params}`, {
		cache: 'no-store',
	});

	assertSafeIntegers([
		result.totalSales,
		result.totalOrders,
		result.averageOrderAmount,
		...result.items.flatMap(({ sales, orderCount }) => [sales, orderCount]),
	]);

	return result;
}

export async function getTopProducts(query: Pick<StatisticsQuery, 'startDate' | 'endDate'>) {
	const params = new URLSearchParams({
		startDate: query.startDate,
		endDate: query.endDate,
	});

	const result = await api<TopProduct[]>(`/admin/statistics/top-products?${params}`, {
		cache: 'no-store',
	});

	assertSafeIntegers(result.map(({ totalQuantity }) => totalQuantity));

	return result;
}
