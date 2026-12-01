'use client';

import { useState } from 'react';
import { CalendarIcon } from 'lucide-react';
import type { DateRange } from 'react-day-picker';
import { ko } from 'react-day-picker/locale';

import { Calendar } from '@/components/ui/calendar';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';
import type { AdminOrderSearch } from '@/lib/admin-orders';
import { addDays } from '@/lib/kst-date';

import { FilterChip } from './filter-chip';
import { useOrderSearchNavigation } from './order-search-navigation';

const PRESETS = [
	{ label: '전체 기간', days: undefined },
	{ label: '오늘', days: 1 },
	{ label: '최근 7일', days: 7 },
	{ label: '최근 30일', days: 30 },
] as const;

type Preset = (typeof PRESETS)[number];

function toDate(value: string) {
	const [year, month, day] = value.split('-').map(Number);
	return new Date(year, month - 1, day);
}

function toValue(date: Date) {
	const month = String(date.getMonth() + 1).padStart(2, '0');
	const day = String(date.getDate()).padStart(2, '0');
	return `${date.getFullYear()}-${month}-${day}`;
}

function presetRange(today: string, { days }: Preset) {
	if (days === undefined) return { startDate: undefined, endDate: undefined };
	return { startDate: addDays(today, -(days - 1)), endDate: today };
}

function selectedRange(
	pendingStart: Date | undefined,
	{ startDate, endDate }: AdminOrderSearch
): DateRange | undefined {
	if (pendingStart) return { from: pendingStart, to: undefined };
	if (startDate && endDate) return { from: toDate(startDate), to: toDate(endDate) };
	return undefined;
}

type Props = { today: string; labelledBy: string };

export function OrderDateRangeFilter(props: Props) {
	const { resetCount } = useOrderSearchNavigation();
	return <DateRangeFilter key={resetCount} {...props} />;
}

function DateRangeFilter({ today, labelledBy }: Props) {
	const { search, updateCondition } = useOrderSearchNavigation();
	const { startDate, endDate } = search;
	const [customPicked, setCustomPicked] = useState(false);
	const [open, setOpen] = useState(false);
	const [pendingStart, setPendingStart] = useState<Date>();

	const activePreset = PRESETS.find((preset) => {
		const range = presetRange(today, preset);
		return range.startDate === startDate && range.endDate === endDate;
	});
	const customActive = customPicked || activePreset === undefined;
	const selected = selectedRange(pendingStart, search);
	const todayDate = toDate(today);
	const fieldLabel =
		startDate && endDate ? `${startDate.slice(5)} ~ ${endDate.slice(5)}` : '기간 선택';

	function handleOpenChange(nextOpen: boolean) {
		setOpen(nextOpen);
		setPendingStart(undefined);
	}

	function handlePresetClick(preset: Preset) {
		setCustomPicked(false);
		updateCondition(presetRange(today, preset));
	}

	function handleCustomClick() {
		setCustomPicked(true);
		handleOpenChange(true);
	}

	function handleDayClick(day: Date) {
		if (pendingStart === undefined) {
			setPendingStart(day);
			return;
		}
		const [from, to] = day < pendingStart ? [day, pendingStart] : [pendingStart, day];
		updateCondition({ startDate: toValue(from), endDate: toValue(to) });
		handleOpenChange(false);
	}

	return (
		<div role='group' aria-labelledby={labelledBy} className='flex flex-wrap items-center gap-2xs'>
			{PRESETS.map((preset) => (
				<FilterChip
					key={preset.label}
					active={!customActive && activePreset === preset}
					onClick={() => handlePresetClick(preset)}>
					{preset.label}
				</FilterChip>
			))}
			<FilterChip active={customActive} onClick={handleCustomClick}>
				직접 선택
			</FilterChip>
			{customActive && (
				<Popover open={open} onOpenChange={handleOpenChange}>
					<PopoverTrigger asChild>
						<button
							type='button'
							aria-label={`주문일 기간, ${fieldLabel}`}
							className='ml-xs inline-flex h-9 w-[168px] shrink-0 items-center gap-xs rounded-md border border-border-default bg-bg-surface px-sm text-body-medium tabular-nums outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring'>
							<CalendarIcon aria-hidden='true' className='size-4 shrink-0 text-text-secondary' />
							{fieldLabel}
						</button>
					</PopoverTrigger>
					<PopoverContent align='start' aria-label='주문일 기간 선택' className='w-auto'>
						<Calendar
							mode='range'
							locale={ko}
							numberOfMonths={2}
							defaultMonth={selected?.from ?? todayDate}
							endMonth={todayDate}
							disabled={{ after: todayDate }}
							selected={selected}
							onDayClick={handleDayClick}
						/>
					</PopoverContent>
				</Popover>
			)}
		</div>
	);
}
