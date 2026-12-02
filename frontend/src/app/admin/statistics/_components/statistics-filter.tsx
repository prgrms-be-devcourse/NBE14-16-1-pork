'use client';

import { useState, useTransition } from 'react';
import { useRouter } from 'next/navigation';
import { CalendarIcon } from 'lucide-react';
import type { DateRange } from 'react-day-picker';
import { ko } from 'react-day-picker/locale';

import { Button } from '@/components/ui/button';
import { Calendar } from '@/components/ui/calendar';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';
import { validateStatisticsRange, type StatisticsQuery } from '@/lib/admin-statistics';
import { addDays } from '@/lib/kst-date';

const PRESETS = [
	{ label: '오늘', days: 1 },
	{ label: '최근 7일', days: 7 },
	{ label: '최근 30일', days: 30 },
] as const;

function toCalendarDate(value: string) {
	const [year, month, day] = value.split('-').map(Number);
	const date = new Date(0);

	date.setFullYear(year, month - 1, day);
	date.setHours(0, 0, 0, 0);

	return date;
}

function toDateValue(date: Date) {
	const year = String(date.getFullYear()).padStart(4, '0');
	const month = String(date.getMonth() + 1).padStart(2, '0');
	const day = String(date.getDate()).padStart(2, '0');

	return `${year}-${month}-${day}`;
}

export function StatisticsFilter({ query, today }: { query: StatisticsQuery; today: string }) {
	const router = useRouter();
	const [isPending, startTransition] = useTransition();
	const [open, setOpen] = useState(false);
	const [pendingStart, setPendingStart] = useState<Date>();
	const [selectionError, setSelectionError] = useState<string | null>(null);

	const { startDate, endDate, period } = query;
	const todayDate = toCalendarDate(today);

	const selected: DateRange = pendingStart
		? { from: pendingStart }
		: { from: toCalendarDate(startDate), to: toCalendarDate(endDate) };

	const isCustomRange = !PRESETS.some(
		({ days }) => startDate === addDays(today, -(days - 1)) && endDate === today
	);

	function navigate(next: StatisticsQuery) {
		if (isPending) return;

		const params = new URLSearchParams(next);

		startTransition(() => {
			router.push(`/admin/statistics?${params}`, { scroll: false });
		});
	}

	function handleOpenChange(nextOpen: boolean) {
		setOpen(nextOpen);
		setPendingStart(undefined);
		setSelectionError(null);
	}

	function handlePreset(days: number) {
		handleOpenChange(false);

		navigate({
			...query,
			startDate: addDays(today, -(days - 1)),
			endDate: today,
		});
	}

	function handleDayClick(day: Date) {
		if (isPending) return;

		if (!pendingStart) {
			setPendingStart(day);
			setSelectionError(null);
			return;
		}

		const [from, to] = day < pendingStart ? [day, pendingStart] : [pendingStart, day];
		const nextStart = toDateValue(from);
		const nextEnd = toDateValue(to);
		const error = validateStatisticsRange(nextStart, nextEnd, today);

		if (error) {
			setSelectionError(error);
			return;
		}

		handleOpenChange(false);

		navigate({
			...query,
			startDate: nextStart,
			endDate: nextEnd,
		});
	}

	return (
		<section
			aria-labelledby='statistics-filter-title'
			className='flex flex-col gap-md rounded-lg border border-border-default bg-bg-surface p-lg'>
			<h2 id='statistics-filter-title' className='text-heading-h4'>
				조회 조건
			</h2>

			<div role='group' aria-label='조회 기간' className='flex flex-wrap items-center gap-xs'>
				{PRESETS.map(({ label, days }) => {
					const active = startDate === addDays(today, -(days - 1)) && endDate === today;

					return (
						<Button
							key={days}
							type='button'
							size='sm'
							variant={active ? 'default' : 'outline'}
							aria-pressed={active}
							disabled={isPending}
							onClick={() => handlePreset(days)}>
							{label}
						</Button>
					);
				})}

				<Popover open={open} onOpenChange={handleOpenChange}>
					<PopoverTrigger asChild>
						<Button
							type='button'
							size='sm'
							variant={isCustomRange ? 'default' : 'outline'}
							disabled={isPending}>
							<CalendarIcon aria-hidden='true' />
							직접 선택
						</Button>
					</PopoverTrigger>
					<PopoverContent align='start' className='w-auto max-w-[calc(100vw-2rem)]'>
						<Calendar
							mode='range'
							locale={ko}
							numberOfMonths={1}
							defaultMonth={selected.from ?? todayDate}
							endMonth={todayDate}
							disabled={{ after: todayDate }}
							selected={selected}
							onDayClick={handleDayClick}
						/>
						<p className='mt-xs text-body-small text-text-secondary'>
							{pendingStart ? '종료일을 선택해 주세요.' : '시작일을 선택해 주세요.'}
						</p>
						{selectionError && (
							<p role='alert' className='mt-xs text-body-small text-text-danger'>
								{selectionError}
							</p>
						)}
					</PopoverContent>
				</Popover>
			</div>

			<p className='text-body-medium tabular-nums'>
				{startDate} ~ {endDate}
			</p>

			<div className='flex flex-wrap items-center justify-between gap-sm'>
				<div role='group' aria-label='매출 집계 단위' className='flex items-center gap-xs'>
					{(['DAILY', 'MONTHLY'] as const).map((value) => (
						<Button
							key={value}
							type='button'
							size='sm'
							variant={period === value ? 'default' : 'outline'}
							aria-pressed={period === value}
							disabled={isPending}
							onClick={() => navigate({ ...query, period: value })}>
							{value === 'DAILY' ? '일별' : '월별'}
						</Button>
					))}
				</div>

				{isPending && (
					<p role='status' className='text-body-small text-text-secondary'>
						조회 중…
					</p>
				)}
			</div>

			<p className='text-caption text-text-secondary'>
				한국 시간 기준으로 최대 366일까지 조회할 수 있습니다.
			</p>
		</section>
	);
}
