package com.gridsandcircles.order.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.product.entity.Product;

class OrderTest {

	private static final String EMAIL = "customer@example.com";
	private static final String ADDRESS = "서울시 강남구 테헤란로 1";
	private static final String POSTCODE = "06236";

	private Product createProduct(int price) {
		return Product.builder().name("Columbia Nariño").price(price).build();
	}

	private Order createOrder(List<OrderLine> orderLines) {
		return Order.create(EMAIL, ADDRESS, POSTCODE, orderLines);
	}

	private Order createOrder(OrderLine... orderLines) {
		return createOrder(Arrays.asList(orderLines));
	}

	private void assertInvalid(Runnable action, ErrorCode errorCode) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(errorCode);
	}

	@Test
	@DisplayName("주문을 생성하면 배송 전 상태이고, 주문 당시 가격으로 총액을 계산한다")
	void create() {
		Order order = createOrder(
			new OrderLine(createProduct(5000), 2),
			new OrderLine(createProduct(7000), 1));

		assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
		assertThat(order.getOrderItems()).extracting(OrderItem::getUnitPrice).containsExactly(5000, 7000);
		assertThat(order.getOrderItems()).allSatisfy(item -> assertThat(item.getOrder()).isSameAs(order));
		assertThat(order.getTotalPrice()).isEqualTo(17000);
	}

	@Test
	@DisplayName("주문 후 상품 가격이 바뀌어도 주문 상품의 가격은 그대로다")
	void keepUnitPriceAfterProductPriceChange() {
		Product product = createProduct(5000);
		Order order = createOrder(new OrderLine(product, 1));

		product.update(product.getName(), 9000, null, null);

		assertThat(order.getOrderItems().get(0).getUnitPrice()).isEqualTo(5000);
		assertThat(order.getTotalPrice()).isEqualTo(5000);
	}

	@Test
	@DisplayName("같은 상품이 여러 번 들어오면 한 줄로 합치고 수량을 더한다")
	void mergeSameProduct() {
		Product product = createProduct(5000);

		Order order = createOrder(new OrderLine(product, 1), new OrderLine(product, 2));

		assertThat(order.getOrderItems()).hasSize(1);
		assertThat(order.getOrderItems().get(0).getQuantity()).isEqualTo(3);
		assertThat(order.getTotalPrice()).isEqualTo(15000);
	}

	@Test
	@DisplayName("주문 상품 목록은 밖에서 바꿀 수 없다")
	void orderItemsAreUnmodifiable() {
		Order order = createOrder(new OrderLine(createProduct(5000), 1));

		assertThatThrownBy(() -> order.getOrderItems().clear())
			.isInstanceOf(UnsupportedOperationException.class);
	}

	@Test
	@DisplayName("상품이 없으면 주문을 생성할 수 없다")
	void createWithoutItems() {
		assertInvalid(() -> createOrder(List.of()), ErrorCode.INVALID_REQUEST);
		assertInvalid(() -> createOrder((List<OrderLine>)null), ErrorCode.INVALID_REQUEST);

		List<OrderLine> withNullLine = new ArrayList<>();
		withNullLine.add(null);
		assertInvalid(() -> createOrder(withNullLine), ErrorCode.INVALID_REQUEST);
		assertInvalid(() -> createOrder(new OrderLine(null, 1)), ErrorCode.INVALID_REQUEST);
	}

	@ParameterizedTest
	@ValueSource(ints = {0, -1})
	@DisplayName("수량이 1 미만이면 주문할 수 없다")
	void createWithInvalidQuantity(int quantity) {
		assertInvalid(() -> createOrder(new OrderLine(createProduct(5000), quantity)), ErrorCode.INVALID_QUANTITY);
	}

	@Test
	@DisplayName("삭제된 상품은 주문할 수 없다")
	void createWithDeletedProduct() {
		Product product = createProduct(5000);
		product.delete();

		assertInvalid(() -> createOrder(new OrderLine(product, 1)), ErrorCode.PRODUCT_DELETED);
	}

	@Test
	@DisplayName("상품 한 줄의 금액이 int 범위를 넘으면 주문할 수 없다")
	void createWithItemAmountOverflow() {
		assertInvalid(() -> createOrder(new OrderLine(createProduct(5000), 500_000)), ErrorCode.INVALID_QUANTITY);
	}

	@Test
	@DisplayName("같은 상품을 합친 수량의 금액이 int 범위를 넘으면 주문할 수 없다")
	void createWithMergedAmountOverflow() {
		Product product = createProduct(5000);

		assertInvalid(() -> createOrder(new OrderLine(product, 300_000), new OrderLine(product, 300_000)),
			ErrorCode.INVALID_QUANTITY);
	}

	@Test
	@DisplayName("총액이 int 범위를 넘으면 주문할 수 없다")
	void createWithTotalPriceOverflow() {
		assertInvalid(() -> createOrder(
				new OrderLine(createProduct(5000), 300_000),
				new OrderLine(createProduct(5000), 300_000)),
			ErrorCode.INVALID_QUANTITY);
	}

	@Test
	@DisplayName("금액이 int 최댓값과 같으면 주문할 수 있다")
	void createWithMaxAmount() {
		Order order = createOrder(new OrderLine(createProduct(Integer.MAX_VALUE), 1));

		assertThat(order.getTotalPrice()).isEqualTo(Integer.MAX_VALUE);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {" ", "abc", "abc@", "@example.com", "a b@example.com", "customer@example"})
	@DisplayName("이메일이 비었거나 형식이 틀리면 주문할 수 없다")
	void createWithInvalidEmail(String email) {
		List<OrderLine> lines = List.of(new OrderLine(createProduct(5000), 1));

		assertInvalid(() -> Order.create(email, ADDRESS, POSTCODE, lines), ErrorCode.INVALID_EMAIL);
	}

	@Test
	@DisplayName("이메일이 255자를 넘으면 주문할 수 없고, 255자까지는 주문할 수 있다")
	void emailLength() {
		List<OrderLine> lines = List.of(new OrderLine(createProduct(5000), 1));
		String domain = "@example.com";
		String maxEmail = "a".repeat(Order.MAX_EMAIL_LENGTH - domain.length()) + domain;

		assertThat(Order.create(maxEmail, ADDRESS, POSTCODE, lines).getEmail()).isEqualTo(maxEmail);
		assertInvalid(() -> Order.create("a" + maxEmail, ADDRESS, POSTCODE, lines), ErrorCode.INVALID_EMAIL);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {" "})
	@DisplayName("주소나 우편번호가 비어 있으면 주문할 수 없다")
	void createWithBlankAddressOrPostcode(String value) {
		List<OrderLine> lines = List.of(new OrderLine(createProduct(5000), 1));

		assertInvalid(() -> Order.create(EMAIL, value, POSTCODE, lines), ErrorCode.INVALID_REQUEST);
		assertInvalid(() -> Order.create(EMAIL, ADDRESS, value, lines), ErrorCode.INVALID_REQUEST);
	}

	@Test
	@DisplayName("주소가 최대 길이를 넘으면 주문할 수 없다")
	void addressLength() {
		List<OrderLine> lines = List.of(new OrderLine(createProduct(5000), 1));
		String maxAddress = "가".repeat(Order.MAX_ADDRESS_LENGTH);

		assertThat(Order.create(EMAIL, maxAddress, POSTCODE, lines).getAddress()).isEqualTo(maxAddress);
		assertInvalid(() -> Order.create(EMAIL, maxAddress + "가", POSTCODE, lines),
			ErrorCode.INVALID_REQUEST);
	}

	@Test
	@DisplayName("5자리 숫자 우편번호로 주문할 수 있다")
	void createWithPostcode() {
		List<OrderLine> lines = List.of(new OrderLine(createProduct(5000), 1));

		assertThat(Order.create(EMAIL, ADDRESS, "06236", lines).getPostcode()).isEqualTo("06236");
	}

	@ParameterizedTest
	@ValueSource(strings = {"6236", "062361", "abc12", " 06236", "06236 ", "06-23", "０６２３６"})
	@DisplayName("우편번호가 5자리 숫자가 아니면 주문할 수 없다")
	void createWithInvalidPostcode(String postcode) {
		List<OrderLine> lines = List.of(new OrderLine(createProduct(5000), 1));

		assertThatThrownBy(() -> Order.create(EMAIL, ADDRESS, postcode, lines))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode", "message")
			.containsExactly(ErrorCode.INVALID_REQUEST, "우편번호는 5자리 숫자여야 합니다.");
	}
}
