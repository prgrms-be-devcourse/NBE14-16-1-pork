package com.gridsandcircles.product.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;

class ProductTest {

	private Product createProduct() {
		return Product.builder()
			.name("Columbia Nariño")
			.price(5000)
			.description("콜롬비아 원두")
			.imageUrl("https://example.com/columbia.png")
			.build();
	}

	@Test
	@DisplayName("상품을 생성하면 삭제되지 않은 상태다")
	void create() {
		Product product = createProduct();

		assertThat(product.getName()).isEqualTo("Columbia Nariño");
		assertThat(product.getPrice()).isEqualTo(5000);
		assertThat(product.isDeleted()).isFalse();
	}

	@ParameterizedTest
	@ValueSource(ints = {0, -1000})
	@DisplayName("가격이 0 이하이면 상품을 생성할 수 없다")
	void createWithInvalidPrice(int price) {
		assertThatThrownBy(() -> Product.builder().name("원두").price(price).build())
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_PRICE);
	}

	@Test
	@DisplayName("상품 정보를 수정한다")
	void update() {
		Product product = createProduct();

		product.update("Brazil Serra", 6000, "브라질 원두", null);

		assertThat(product.getName()).isEqualTo("Brazil Serra");
		assertThat(product.getPrice()).isEqualTo(6000);
		assertThat(product.getDescription()).isEqualTo("브라질 원두");
		assertThat(product.getImageUrl()).isNull();
	}

	@Test
	@DisplayName("가격이 0 이하이면 상품을 수정할 수 없다")
	void updateWithInvalidPrice() {
		Product product = createProduct();

		assertThatThrownBy(() -> product.update("원두", 0, null, null))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_PRICE);
		assertThat(product.getPrice()).isEqualTo(5000);
	}

	@Test
	@DisplayName("삭제된 상품은 수정할 수 없다")
	void updateDeletedProduct() {
		Product product = createProduct();
		product.delete();

		assertThatThrownBy(() -> product.update("원두", 6000, null, null))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PRODUCT_DELETED);
	}

	@Test
	@DisplayName("상품을 삭제하면 소프트 삭제 상태가 된다")
	void delete() {
		Product product = createProduct();

		product.delete();

		assertThat(product.isDeleted()).isTrue();
	}

	@Test
	@DisplayName("삭제되지 않은 상품은 주문할 수 있다")
	void validateOrderable() {
		Product product = createProduct();

		assertThatCode(product::validateOrderable).doesNotThrowAnyException();
	}

	@Test
	@DisplayName("삭제된 상품은 주문할 수 없다")
	void validateOrderableDeletedProduct() {
		Product product = createProduct();
		product.delete();

		assertThatThrownBy(product::validateOrderable)
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PRODUCT_DELETED);
	}
}
