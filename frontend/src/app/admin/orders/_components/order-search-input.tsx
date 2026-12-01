'use client';

import { useState, type ChangeEvent, type CompositionEvent, type KeyboardEvent } from 'react';
import { SearchIcon, XIcon } from 'lucide-react';

import { useOrderSearchNavigation } from './order-search-navigation';

export function OrderSearchInput() {
	const { search, resetCount, scheduleKeyword, submitKeyword } = useOrderSearchNavigation();
	const urlKeyword = search.keyword ?? '';
	const [value, setValue] = useState(urlKeyword);
	const [requestedKeyword, setRequestedKeyword] = useState(urlKeyword);
	const [seen, setSeen] = useState({ urlKeyword, resetCount });

	if (seen.urlKeyword !== urlKeyword || seen.resetCount !== resetCount) {
		setSeen({ urlKeyword, resetCount });
		if (seen.resetCount !== resetCount || urlKeyword !== requestedKeyword) {
			setValue(urlKeyword);
			setRequestedKeyword(urlKeyword);
		}
	}

	function schedule(next: string) {
		setRequestedKeyword(next.trim());
		scheduleKeyword(next);
	}

	function submit(next: string) {
		setRequestedKeyword(next.trim());
		submitKeyword(next);
	}

	function handleChange(event: ChangeEvent<HTMLInputElement>) {
		setValue(event.target.value);
		if ((event.nativeEvent as InputEvent).isComposing) return;
		schedule(event.target.value);
	}

	function handleCompositionEnd(event: CompositionEvent<HTMLInputElement>) {
		schedule(event.currentTarget.value);
	}

	function handleKeyDown(event: KeyboardEvent<HTMLInputElement>) {
		if (event.key !== 'Enter' || event.nativeEvent.isComposing) return;
		submit(event.currentTarget.value);
	}

	function handleClear() {
		setValue('');
		submit('');
	}

	return (
		<div className='relative w-full min-w-0 flex-1'>
			<SearchIcon
				aria-hidden='true'
				className='pointer-events-none absolute top-1/2 left-sm size-4 -translate-y-1/2 text-text-secondary'
			/>
			<input
				type='search'
				aria-label='주문 검색'
				placeholder='주문번호, 주문자 이메일, 상품명'
				value={value}
				onChange={handleChange}
				onCompositionEnd={handleCompositionEnd}
				onKeyDown={handleKeyDown}
				className='h-9 w-full rounded-md border border-border-default bg-bg-surface pr-9 pl-9 text-body-medium placeholder:text-text-placeholder outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 [&::-webkit-search-cancel-button]:hidden'
			/>
			{value && (
				<button
					type='button'
					aria-label='검색어 지우기'
					className='absolute top-1/2 right-xs inline-flex size-7 -translate-y-1/2 items-center justify-center rounded-sm text-text-secondary outline-none hover:bg-bg-subtle focus-visible:ring-3 focus-visible:ring-ring/50'
					onClick={handleClear}>
					<XIcon aria-hidden='true' className='size-4' />
				</button>
			)}
		</div>
	);
}
