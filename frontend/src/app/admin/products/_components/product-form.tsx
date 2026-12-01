'use client';

import { useId, useState, useTransition } from 'react';
import Image from 'next/image';
import Link from 'next/link';

import { Button } from '@/components/ui/button';
import type { Product } from '@/lib/products';
import {
	EMPTY_PRODUCT_FORM,
	hasProductFormErrors,
	isImageUrl,
	MAX_DESCRIPTION_LENGTH,
	MAX_IMAGE_URL_LENGTH,
	MAX_NAME_LENGTH,
	PRODUCT_FORM_FIELD_ORDER,
	validateProductForm,
	type ProductFormErrors,
	type ProductFormValues,
} from '@/lib/product-form';
import { cn } from '@/lib/utils';

import { createProductAction, updateProductAction } from '../actions';

const PREVIEW_SIZE = 140;

const CONTROL_CLASS =
	'w-full rounded-md border border-border-default bg-bg-surface px-sm text-body-medium text-text-primary outline-none placeholder:text-text-placeholder focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 aria-invalid:border-border-danger';

function toFormValues(product: Product | undefined): ProductFormValues {
	if (!product) return EMPTY_PRODUCT_FORM;
	return {
		name: product.name,
		price: String(product.price),
		description: product.description ?? '',
		imageUrl: product.imageUrl ?? '',
	};
}

type FieldProps = {
	id: string;
	label: string;
	isRequired?: boolean;
	hint?: string;
	error?: string;
	children: (describedBy: string | undefined) => React.ReactNode;
};

function Field({ id, label, isRequired = false, hint, error, children }: FieldProps) {
	const hintId = hint ? `${id}-hint` : undefined;
	const errorId = error ? `${id}-error` : undefined;
	const describedBy = [errorId, hintId].filter(Boolean).join(' ') || undefined;

	return (
		<div className='flex flex-col gap-xs'>
			<label htmlFor={id} className='text-body-medium'>
				{label}
				{isRequired && <span aria-hidden='true'> *</span>}
			</label>
			{children(describedBy)}
			{error && (
				<p id={errorId} className='text-caption text-text-danger'>
					{error}
				</p>
			)}
			{hint && (
				<p id={hintId} className='text-caption text-text-secondary'>
					{hint}
				</p>
			)}
		</div>
	);
}

function ImagePreview({ imageUrl }: { imageUrl: string }) {
	// 불러오지 못한 주소를 기억해 두고, 주소가 바뀌면 다시 시도한다
	const [failedUrl, setFailedUrl] = useState<string | null>(null);
	const isPreviewable = isImageUrl(imageUrl) && failedUrl !== imageUrl;

	return (
		<div className='flex size-[140px] shrink-0 items-center justify-center overflow-hidden rounded-md border border-dashed border-border-disabled bg-bg-placeholder'>
			{isPreviewable ? (
				// 관리자가 입력한 외부 이미지 주소를 그대로 보여주므로 최적화(remotePatterns)를 쓰지 않는다
				<Image
					key={imageUrl}
					src={imageUrl}
					alt='상품 사진 미리보기'
					width={PREVIEW_SIZE}
					height={PREVIEW_SIZE}
					unoptimized
					className='size-full object-cover'
					onError={() => setFailedUrl(imageUrl)}
				/>
			) : (
				<span className='text-caption text-text-secondary'>
					{failedUrl === imageUrl && imageUrl !== '' ? '불러올 수 없음' : '미리보기'}
				</span>
			)}
		</div>
	);
}

// 상품 등록·수정 폼. product가 있으면 수정, 없으면 등록이다
export function ProductForm({ product }: { product?: Product }) {
	const [values, setValues] = useState<ProductFormValues>(() => toFormValues(product));
	const [fieldErrors, setFieldErrors] = useState<ProductFormErrors>({});
	const [errorMessage, setErrorMessage] = useState<string | null>(null);
	const [isPending, startTransition] = useTransition();
	// 이전 화면이 숨겨진 채 남아 있을 수 있어(뒤로 가기용) 폼마다 다른 id를 쓴다
	const formId = useId();
	const fieldId = (key: keyof ProductFormValues) => `${formId}-${key}`;

	function handleChange(key: keyof ProductFormValues) {
		return (event: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => {
			const { value } = event.target;
			setValues((prev) => ({ ...prev, [key]: value }));
			// 고친 칸의 오류는 지운다. 저장할 때 다시 검사한다
			setFieldErrors((prev) => ({ ...prev, [key]: undefined }));
		};
	}

	function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
		event.preventDefault();
		const errors = validateProductForm(values);
		setFieldErrors(errors);
		setErrorMessage(null);
		if (hasProductFormErrors(errors)) {
			const firstInvalidKey = PRODUCT_FORM_FIELD_ORDER.find((key) => errors[key]);
			if (firstInvalidKey) document.getElementById(fieldId(firstInvalidKey))?.focus();
			return;
		}

		startTransition(async () => {
			// 성공하면 서버 함수가 상품 목록으로 이동시키므로 결과는 실패일 때만 온다
			const result = product
				? await updateProductAction(product.productId, values)
				: await createProductAction(values);
			setFieldErrors(result.fieldErrors);
			setErrorMessage(result.errorMessage);
		});
	}

	return (
		<form noValidate onSubmit={handleSubmit} className='flex flex-col gap-lg'>
			{errorMessage && (
				<p
					role='alert'
					className='rounded-md border border-border-danger px-md py-sm text-body-medium text-text-danger'>
					{errorMessage}
				</p>
			)}

			<div className='flex flex-col gap-xs'>
				<span className='text-body-medium'>상품 사진</span>
				<div className='flex items-start gap-md'>
					<ImagePreview imageUrl={values.imageUrl.trim()} />
					<div className='min-w-0 flex-1'>
						<Field
							id={fieldId('imageUrl')}
							label='이미지 주소'
							hint='이미지 주소(https://…)를 입력하면 왼쪽에서 미리 볼 수 있습니다.'
							error={fieldErrors.imageUrl}>
							{(describedBy) => (
								<input
									id={fieldId('imageUrl')}
									name='imageUrl'
									type='url'
									inputMode='url'
									autoComplete='off'
									placeholder='https://'
									maxLength={MAX_IMAGE_URL_LENGTH}
									value={values.imageUrl}
									onChange={handleChange('imageUrl')}
									aria-invalid={fieldErrors.imageUrl ? true : undefined}
									aria-describedby={describedBy}
									className={cn(CONTROL_CLASS, 'h-(--size-control-md)')}
								/>
							)}
						</Field>
					</div>
				</div>
			</div>

			<Field id={fieldId('name')} label='상품명' isRequired error={fieldErrors.name}>
				{(describedBy) => (
					<input
						id={fieldId('name')}
						name='name'
						type='text'
						autoComplete='off'
						placeholder='예) Columbia Nariño'
						maxLength={MAX_NAME_LENGTH}
						value={values.name}
						onChange={handleChange('name')}
						aria-required='true'
						aria-invalid={fieldErrors.name ? true : undefined}
						aria-describedby={describedBy}
						className={cn(CONTROL_CLASS, 'h-(--size-control-md)')}
					/>
				)}
			</Field>

			<Field
				id={fieldId('price')}
				label='가격 (원)'
				isRequired
				hint='가격을 바꿔도 이미 접수된 주문은 주문 당시 가격이 유지됩니다.'
				error={fieldErrors.price}>
				{(describedBy) => (
					<input
						id={fieldId('price')}
						name='price'
						type='text'
						inputMode='numeric'
						autoComplete='off'
						placeholder='0'
						value={values.price}
						onChange={handleChange('price')}
						aria-required='true'
						aria-invalid={fieldErrors.price ? true : undefined}
						aria-describedby={describedBy}
						className={cn(CONTROL_CLASS, 'h-(--size-control-md) tabular-nums')}
					/>
				)}
			</Field>

			<Field id={fieldId('description')} label='상품 설명' error={fieldErrors.description}>
				{(describedBy) => (
					<textarea
						id={fieldId('description')}
						name='description'
						rows={5}
						placeholder='원산지, 로스팅, 맛 노트 등'
						maxLength={MAX_DESCRIPTION_LENGTH}
						value={values.description}
						onChange={handleChange('description')}
						aria-invalid={fieldErrors.description ? true : undefined}
						aria-describedby={describedBy}
						className={cn(CONTROL_CLASS, 'resize-y py-sm')}
					/>
				)}
			</Field>

			<div className='flex justify-end gap-sm'>
				<Button asChild variant='outline'>
					<Link href='/admin/products'>취소</Link>
				</Button>
				<Button type='submit' disabled={isPending}>
					{isPending ? '저장 중' : '저장'}
				</Button>
			</div>
		</form>
	);
}
