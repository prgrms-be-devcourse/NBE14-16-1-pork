import type { CSSProperties } from 'react';

import { PAGE_SIZE } from '@/lib/admin-orders';

export const TABLE_FRAME_STYLE = {
	'--table-head-height': '2.75rem',
	'--table-row-height': '2.5rem',
	'--table-rows': PAGE_SIZE,
} as CSSProperties;

export const TABLE_FRAME_HEIGHT_CLASS =
	'h-[calc(var(--table-head-height)+var(--table-row-height)*var(--table-rows)+2px)]';

export const STAT_CARD_CLASS =
	'flex flex-col gap-2xs rounded-lg border border-border-default bg-bg-surface px-md py-sm';
