package com.gridsandcircles.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.product.dto.AdminProductResponse;
import com.gridsandcircles.product.dto.ProductCreateRequest;
import com.gridsandcircles.product.dto.ProductResponse;
import com.gridsandcircles.product.dto.ProductUpdateRequest;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

	@Mock
	private ProductRepository productRepository;

	@InjectMocks
	private ProductService productService;

	private Product createProduct(Integer id, String name, int price) {
		Product product = Product.builder()
			.name(name)
			.price(price)
			.description(name + " 설명")
			.imageUrl("https://example.com/" + id + ".png")
			.build();
		ReflectionTestUtils.setField(product, "id", id);
		return product;
	}

	@Test
	@DisplayName("상품 목록을 응답 DTO로 변환해 반환한다")
	void getProducts() {
		given(productRepository.findAllByIsDeletedFalseOrderByIdAsc()).willReturn(List.of(
			createProduct(1, "Columbia Nariño", 5000),
			createProduct(2, "Brazil Serra", 6000)
		));

		List<ProductResponse> responses = productService.getProducts();

		assertThat(responses).containsExactly(
			new ProductResponse(1, "Columbia Nariño", 5000, "Columbia Nariño 설명", "https://example.com/1.png"),
			new ProductResponse(2, "Brazil Serra", 6000, "Brazil Serra 설명", "https://example.com/2.png")
		);
	}

	@Test
	@DisplayName("관리자 상품 목록은 삭제된 상품을 포함하고 삭제 여부를 함께 반환한다")
	void getAdminProducts() {
		Product active = createProduct(1, "Columbia Nariño", 5000);
		Product deleted = createProduct(2, "Brazil Serra", 6000);
		deleted.delete();
		given(productRepository.findAllByOrderByIdAsc()).willReturn(List.of(active, deleted));

		List<AdminProductResponse> responses = productService.getAdminProducts(null);

		assertThat(responses).extracting(AdminProductResponse::productId).containsExactly(1, 2);
		assertThat(responses).extracting(AdminProductResponse::isDeleted).containsExactly(false, true);
		assertThat(responses.get(0).name()).isEqualTo("Columbia Nariño");
		assertThat(responses.get(0).price()).isEqualTo(5000);
		then(productRepository).should(never()).findAllByIsDeletedOrderByIdAsc(anyBoolean());
	}

	@ParameterizedTest
	@ValueSource(booleans = {true, false})
	@DisplayName("관리자 상품 목록에 삭제 여부를 주면 해당 조건으로만 조회한다")
	void getAdminProductsFilteredByIsDeleted(boolean isDeleted) {
		Product product = createProduct(1, "Columbia Nariño", 5000);
		if (isDeleted) {
			product.delete();
		}
		given(productRepository.findAllByIsDeletedOrderByIdAsc(isDeleted)).willReturn(List.of(product));

		List<AdminProductResponse> responses = productService.getAdminProducts(isDeleted);

		assertThat(responses).extracting(AdminProductResponse::isDeleted).containsExactly(isDeleted);
		then(productRepository).should(never()).findAllByOrderByIdAsc();
	}

	@Test
	@DisplayName("상품이 없으면 빈 목록을 반환한다")
	void getProductsEmpty() {
		given(productRepository.findAllByIsDeletedFalseOrderByIdAsc()).willReturn(List.of());

		assertThat(productService.getProducts()).isEmpty();
	}

	@Test
	@DisplayName("상품 상세를 응답 DTO로 반환한다")
	void getProduct() {
		given(productRepository.findByIdAndIsDeletedFalse(1))
			.willReturn(Optional.of(createProduct(1, "Columbia Nariño", 5000)));

		ProductResponse response = productService.getProduct(1);

		assertThat(response.productId()).isEqualTo(1);
		assertThat(response.name()).isEqualTo("Columbia Nariño");
		assertThat(response.price()).isEqualTo(5000);
	}

	@Test
	@DisplayName("없거나 삭제된 상품을 조회하면 PRODUCT_NOT_FOUND 예외가 발생한다")
	void getProductNotFound() {
		given(productRepository.findByIdAndIsDeletedFalse(999)).willReturn(Optional.empty());

		assertThatThrownBy(() -> productService.getProduct(999))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("상품을 등록하고 생성된 상품을 응답 DTO로 반환한다")
	void createProduct() {
		ProductCreateRequest request = new ProductCreateRequest(
			"Ethiopia Sidamo", 7000, "에티오피아 원두", "https://example.com/4.png");
		given(productRepository.save(any(Product.class))).willAnswer(invocation -> {
			Product saved = invocation.getArgument(0);
			ReflectionTestUtils.setField(saved, "id", 4);
			return saved;
		});

		ProductResponse response = productService.createProduct(request);

		assertThat(response).isEqualTo(
			new ProductResponse(4, "Ethiopia Sidamo", 7000, "에티오피아 원두", "https://example.com/4.png"));
	}

	@Test
	@DisplayName("가격이 0 이하이면 INVALID_PRICE 예외가 발생하고 저장하지 않는다")
	void createProductInvalidPrice() {
		ProductCreateRequest request = new ProductCreateRequest("Ethiopia Sidamo", 0, null, null);

		assertThatThrownBy(() -> productService.createProduct(request))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_PRICE);
		then(productRepository).should(never()).save(any(Product.class));
	}

	@Test
	@DisplayName("상품을 삭제하면 삭제 상태로 바뀐다")
	void deleteProduct() {
		Product product = createProduct(1, "Columbia Nariño", 5000);
		given(productRepository.findById(1)).willReturn(Optional.of(product));

		productService.deleteProduct(1);

		assertThat(product.isDeleted()).isTrue();
	}

	@Test
	@DisplayName("없는 상품을 삭제하면 PRODUCT_NOT_FOUND 예외가 발생한다")
	void deleteProductNotFound() {
		given(productRepository.findById(999)).willReturn(Optional.empty());

		assertThatThrownBy(() -> productService.deleteProduct(999))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("이미 삭제된 상품을 삭제하면 PRODUCT_NOT_FOUND 예외가 발생한다")
	void deleteProductAlreadyDeleted() {
		Product product = createProduct(1, "Columbia Nariño", 5000);
		product.delete();
		given(productRepository.findById(1)).willReturn(Optional.of(product));

		assertThatThrownBy(() -> productService.deleteProduct(1))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("상품을 수정하면 전체 값이 바뀌고 수정된 상품을 반환한다")
	void updateProduct() {
		Product product = createProduct(1, "Columbia Nariño", 5000);
		given(productRepository.findById(1)).willReturn(Optional.of(product));
		ProductUpdateRequest request = new ProductUpdateRequest("Columbia Huila", 5500, null, null);

		ProductResponse response = productService.updateProduct(1, request);

		assertThat(response).isEqualTo(new ProductResponse(1, "Columbia Huila", 5500, null, null));
		assertThat(product.getName()).isEqualTo("Columbia Huila");
		assertThat(product.getDescription()).isNull();
	}

	@Test
	@DisplayName("없는 상품을 수정하면 PRODUCT_NOT_FOUND 예외가 발생한다")
	void updateProductNotFound() {
		given(productRepository.findById(999)).willReturn(Optional.empty());
		ProductUpdateRequest request = new ProductUpdateRequest("Columbia Huila", 5500, null, null);

		assertThatThrownBy(() -> productService.updateProduct(999, request))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("삭제된 상품을 수정하면 PRODUCT_DELETED 예외가 발생한다")
	void updateDeletedProduct() {
		Product product = createProduct(1, "Columbia Nariño", 5000);
		product.delete();
		given(productRepository.findById(1)).willReturn(Optional.of(product));
		ProductUpdateRequest request = new ProductUpdateRequest("Columbia Huila", 5500, null, null);

		assertThatThrownBy(() -> productService.updateProduct(1, request))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PRODUCT_DELETED);
	}

	@Test
	@DisplayName("가격을 0 이하로 수정하면 INVALID_PRICE 예외가 발생하고 값이 바뀌지 않는다")
	void updateProductInvalidPrice() {
		Product product = createProduct(1, "Columbia Nariño", 5000);
		given(productRepository.findById(1)).willReturn(Optional.of(product));
		ProductUpdateRequest request = new ProductUpdateRequest("Columbia Huila", 0, null, null);

		assertThatThrownBy(() -> productService.updateProduct(1, request))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_PRICE);
		assertThat(product.getName()).isEqualTo("Columbia Nariño");
		assertThat(product.getPrice()).isEqualTo(5000);
	}
}
