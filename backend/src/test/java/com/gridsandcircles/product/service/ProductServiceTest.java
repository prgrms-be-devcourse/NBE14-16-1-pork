package com.gridsandcircles.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.product.dto.ProductResponse;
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
}
