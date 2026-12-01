import { ProductForm } from '../_components/product-form';
import { ProductFormShell } from '../_components/product-form-shell';

// 관리자 상품 등록 (/admin/products/new)
export default function AdminProductNewPage() {
	return (
		<ProductFormShell title='상품 등록'>
			<ProductForm />
		</ProductFormShell>
	);
}
