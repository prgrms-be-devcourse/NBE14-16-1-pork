import { API_BASE_URL } from '@/lib/env';

type APIResponse<T> = {
	code: number;
	message: string | null;
	content: T;
};

const SUCCESS_CODE = 200;

export class APIError extends Error {
	readonly code: number | null;
	readonly status: number | null;

	constructor({
		code,
		status,
		message,
	}: {
		code: number | null;
		status: number | null;
		message: string;
	}) {
		super(message);
		this.name = 'APIError';
		this.code = code;
		this.status = status;
	}
}

function isAbortError(error: unknown) {
	return error instanceof DOMException && error.name === 'AbortError';
}

export async function api<T>(path: string, init?: RequestInit): Promise<T> {
	const headers = new Headers(init?.headers);
	if (typeof init?.body === 'string' && !headers.has('Content-Type')) {
		headers.set('Content-Type', 'application/json');
	}

	const response = await fetch(`${API_BASE_URL}/api/v1${path}`, { ...init, headers }).catch(
		(error: unknown) => {
			if (isAbortError(error)) throw error;
			throw new APIError({
				code: null,
				status: null,
				message: '서버에 연결할 수 없습니다. 인터넷 연결을 확인한 뒤 다시 시도해 주세요.',
			});
		}
	);

	const body: APIResponse<T> = await response.json().catch((error: unknown) => {
		if (isAbortError(error)) throw error;
		throw new APIError({
			code: null,
			status: response.status,
			message: '서버 응답에 문제가 있습니다. 잠시 후 다시 시도해 주세요.',
		});
	});

	if (body.code !== SUCCESS_CODE) {
		throw new APIError({
			code: body.code,
			status: response.status,
			message: body.message ?? '요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.',
		});
	}

	return body.content;
}
