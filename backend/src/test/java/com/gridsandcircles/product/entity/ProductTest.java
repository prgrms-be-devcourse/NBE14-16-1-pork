package com.gridsandcircles.product.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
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

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {" ", "\t\n"})
	@DisplayName("상품명이 비어 있으면 상품을 생성할 수 없다")
	void createWithBlankName(String name) {
		assertThatThrownBy(() -> Product.builder().name(name).price(5000).build())
			.isInstanceOf(BusinessException.class)
			.hasMessage("상품명을 입력해 주세요.")
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_REQUEST);
	}

	@Test
	@DisplayName("상품명은 100자까지 허용하고, 101자 이상이면 상품을 생성할 수 없다")
	void createWithTooLongName() {
		String maxName = "a".repeat(Product.MAX_NAME_LENGTH);

		assertThat(Product.builder().name(maxName).price(5000).build().getName()).isEqualTo(maxName);
		assertThatThrownBy(() -> Product.builder().name(maxName + "a").price(5000).build())
			.isInstanceOf(BusinessException.class)
			.hasMessage("상품명은 100자 이하로 입력해 주세요.")
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_REQUEST);
	}

	@Test
	@DisplayName("설명이 1000자를 넘으면 상품을 생성할 수 없다")
	void createWithTooLongDescription() {
		String description = "a".repeat(Product.MAX_DESCRIPTION_LENGTH + 1);

		assertThatThrownBy(() -> Product.builder().name("원두").price(5000).description(description).build())
			.isInstanceOf(BusinessException.class)
			.hasMessage("상품 설명은 1000자 이하로 입력해 주세요.")
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_REQUEST);
	}

	@Test
	@DisplayName("이미지 URL이 500자를 넘으면 상품을 생성할 수 없다")
	void createWithTooLongImageUrl() {
		String imageUrl = "a".repeat(Product.MAX_IMAGE_URL_LENGTH + 1);

		assertThatThrownBy(() -> Product.builder().name("원두").price(5000).imageUrl(imageUrl).build())
			.isInstanceOf(BusinessException.class)
			.hasMessage("이미지 URL은 500자 이하로 입력해 주세요.")
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_REQUEST);
	}

	@ParameterizedTest
	@ValueSource(strings = {"http://example.com/kenya.png", "https://cdn.example.com/beans/kenya.jpg?w=300"})
	@DisplayName("이미지 URL이 http:// 또는 https://로 시작하면 그대로 저장한다")
	void createWithHttpImageUrl(String imageUrl) {
		Product product = Product.builder().name("원두").price(5000).imageUrl(imageUrl).build();

		assertThat(product.getImageUrl()).isEqualTo(imageUrl);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {" ", "\t\n"})
	@DisplayName("이미지 URL이 비어 있으면 이미지 없음(null)으로 저장한다")
	void createWithBlankImageUrl(String imageUrl) {
		Product product = Product.builder().name("원두").price(5000).imageUrl(imageUrl).build();

		assertThat(product.getImageUrl()).isNull();
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"ftp://example.com/kenya.png",
		"coffee.png",
		"//cdn.example.com/kenya.png",
		"https://",
		"https://example.com/kenya beans.png",
		" https://example.com/kenya.png"
	})
	@DisplayName("이미지 URL이 http:// 또는 https://로 시작하지 않거나 공백이 있으면 상품을 생성할 수 없다")
	void createWithInvalidImageUrl(String imageUrl) {
		assertThatThrownBy(() -> Product.builder().name("원두").price(5000).imageUrl(imageUrl).build())
			.isInstanceOf(BusinessException.class)
			.hasMessage("이미지 주소는 http:// 또는 https://로 시작해야 합니다.")
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_REQUEST);
	}

	@Test
	@DisplayName("이미지 URL 형식이 틀리면 상품을 수정할 수 없고 기존 값이 유지된다")
	void updateWithInvalidImageUrl() {
		Product product = createProduct();

		assertThatThrownBy(() -> product.update("원두", 6000, null, "coffee.png"))
			.isInstanceOf(BusinessException.class)
			.hasMessage("이미지 주소는 http:// 또는 https://로 시작해야 합니다.")
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_REQUEST);
		assertThat(product.getImageUrl()).isEqualTo("https://example.com/columbia.png");
		assertThat(product.getPrice()).isEqualTo(5000);
	}

	@Test
	@DisplayName("이미지 URL을 빈 문자열로 수정하면 이미지 없음(null)이 된다")
	void updateWithBlankImageUrl() {
		Product product = createProduct();

		product.update("원두", 6000, null, "");

		assertThat(product.getImageUrl()).isNull();
	}

	@Test
	@DisplayName("상품명이 비어 있으면 상품을 수정할 수 없고 기존 값이 유지된다")
	void updateWithBlankName() {
		Product product = createProduct();

		assertThatThrownBy(() -> product.update(" ", 6000, null, null))
			.isInstanceOf(BusinessException.class)
			.hasMessage("상품명을 입력해 주세요.")
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_REQUEST);
		assertThat(product.getName()).isEqualTo("Columbia Nariño");
		assertThat(product.getPrice()).isEqualTo(5000);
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
	@DisplayName("이미 삭제된 상품은 다시 삭제할 수 없다")
	void deleteDeletedProduct() {
		Product product = createProduct();
		product.delete();

		assertThatThrownBy(product::delete)
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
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
