import type { ComponentProps } from 'react';

import { cn } from '@/lib/utils';

export function FilterChip({
	active,
	className,
	...props
}: ComponentProps<'button'> & { active: boolean }) {
	return (
		<button
			type='button'
			aria-pressed={active}
			className={cn(
				'inline-flex h-9 shrink-0 items-center rounded-full px-sm text-body-medium text-text-secondary transition-colors outline-none hover:bg-bg-subtle hover:text-text-primary focus-visible:ring-3 focus-visible:ring-ring/50 motion-reduce:transition-none',
				active && 'bg-bg-inverse text-text-inverse hover:bg-bg-inverse hover:text-text-inverse',
				className
			)}
			{...props}
		/>
	);
}
