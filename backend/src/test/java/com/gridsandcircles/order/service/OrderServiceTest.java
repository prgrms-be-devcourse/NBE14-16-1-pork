package com.gridsandcircles.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.gridsandcircles.global.config.JpaAuditingConfig;
import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.order.dto.OrderCreateRequest;
import com.gridsandcircles.order.dto.OrderCreateRequest.Item;
import com.gridsandcircles.order.dto.OrderCreateResponse;
import com.gridsandcircles.order.dto.OrderHistoryResponse;
import com.gridsandcircles.order.dto.OrderResponse;
import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderCutoffCalculator;
import com.gridsandcircles.order.entity.OrderItem;
import com.gridsandcircles.order.entity.OrderStatus;
import com.gridsandcircles.order.repository.OrderRepository;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;
import com.gridsandcircles.shipment.entity.Shipment;

@DataJpaTest
@Import({JpaAuditingConfig.class, OrderService.class})
@ActiveProfiles("test")
class OrderServiceTest {

	@Autowired
	private OrderService orderService;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private TestEntityManager entityManager;

	private Product saveProduct(int price) {
		return productRepository.save(Product.builder().name("Columbia Nariño").price(price).build());
	}

	private OrderCreateRequest request(Item... items) {
		return new OrderCreateRequest("customer@example.com", "서울시 강남구 테헤란로 1", "06236", List.of(items));
	}

	private void assertError(OrderCreateRequest request, ErrorCode errorCode) {
		assertThatThrownBy(() -> orderService.create(request))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(errorCode);
	}

	@Test
	@DisplayName("주문을 생성하면 상품 현재 가격으로 총액을 계산해 저장한다")
	void create() {
		Product columbia = saveProduct(5000);
		Product brazil = saveProduct(7000);

		OrderCreateResponse response = orderService.create(
			request(new Item(columbia.getId(), 2), new Item(brazil.getId(), 1)));

		assertThat(response.orderId()).isNotNull();
		assertThat(response.email()).isEqualTo("customer@example.com");
		assertThat(response.totalPrice()).isEqualTo(17000);
		assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
		assertThat(response.shipmentId()).isNull();
		assertThat(response.createdAt()).isNotNull();
		assertThat(response.cutoffDate())
			.isEqualTo(OrderCutoffCalculator.calculateCutoffDate(response.createdAt()));

		Order saved = orderRepository.findById(response.orderId()).orElseThrow();
		assertThat(saved.getOrderItems())
			.extracting(OrderItem::getUnitPrice, OrderItem::getQuantity)
			.containsExactlyInAnyOrder(
				tuple(5000, 2),
				tuple(7000, 1));
	}

	@Test
	@DisplayName("같은 상품 ID가 여러 번 오면 한 줄로 합쳐 저장한다")
	void mergeSameProduct() {
		Product product = saveProduct(5000);

		OrderCreateResponse response = orderService.create(
			request(new Item(product.getId(), 1), new Item(product.getId(), 2)));

		Order saved = orderRepository.findById(response.orderId()).orElseThrow();
		assertThat(saved.getOrderItems()).hasSize(1);
		assertThat(saved.getOrderItems().get(0).getQuantity()).isEqualTo(3);
		assertThat(response.totalPrice()).isEqualTo(15000);
	}

	@Test
	@DisplayName("없는 상품이면 PRODUCT_NOT_FOUND")
	void productNotFound() {
		assertError(request(new Item(999, 1)), ErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("삭제된 상품이면 PRODUCT_DELETED")
	void deletedProduct() {
		Product product = saveProduct(5000);
		product.delete();

		assertError(request(new Item(product.getId(), 1)), ErrorCode.PRODUCT_DELETED);
	}

	@Test
	@DisplayName("엔티티 검증 오류는 그대로 전달된다: 이메일 형식, 수량, 빈 상품 목록")
	void entityValidation() {
		Product product = saveProduct(5000);

		assertError(new OrderCreateRequest("abc", "주소", "06236", List.of(new Item(product.getId(), 1))),
			ErrorCode.INVALID_EMAIL);
		assertError(request(new Item(product.getId(), 0)), ErrorCode.INVALID_QUANTITY);
		assertError(request(), ErrorCode.INVALID_REQUEST);
	}

	@Test
	@DisplayName("주문 상세는 주문 당시 단가와 상품명, 배송지를 함께 반환한다")
	void getOrder() {
		Product columbia = saveProduct(5000);
		Product brazil = productRepository.save(Product.builder().name("Brazil Serra").price(7000).build());
		Integer orderId = orderService.create(
			request(new Item(columbia.getId(), 2), new Item(brazil.getId(), 1))).orderId();
		columbia.update(columbia.getName(), 9000, null, null);
		entityManager.flush();
		entityManager.clear();

		OrderResponse response = orderService.getOrder(orderId);

		assertThat(response.orderId()).isEqualTo(orderId);
		assertThat(response.email()).isEqualTo("customer@example.com");
		assertThat(response.address()).isEqualTo("서울시 강남구 테헤란로 1");
		assertThat(response.postcode()).isEqualTo("06236");
		assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
		assertThat(response.totalPrice()).isEqualTo(17000);
		assertThat(response.shipmentId()).isNull();
		assertThat(response.cutoffDate())
			.isEqualTo(OrderCutoffCalculator.calculateCutoffDate(response.createdAt()));
		assertThat(response.createdAt()).isNotNull();
		assertThat(response.updatedAt()).isNotNull();
		assertThat(response.items())
			.extracting(OrderResponse.Item::productId, OrderResponse.Item::productName,
				OrderResponse.Item::quantity, OrderResponse.Item::unitPrice)
			.containsExactlyInAnyOrder(
				tuple(columbia.getId(), "Columbia Nariño", 2, 5000),
				tuple(brazil.getId(), "Brazil Serra", 1, 7000));
	}

	@Test
	@DisplayName("집계된 주문의 상세는 배송 ID와 확정 상태를 반환한다")
	void getConfirmedOrder() {
		Product product = saveProduct(5000);
		Integer orderId = orderService.create(request(new Item(product.getId(), 1))).orderId();
		Order order = orderRepository.findById(orderId).orElseThrow();
		Shipment shipment = entityManager.persist(Shipment.builder()
			.email(order.getEmail())
			.address(order.getAddress())
			.postcode(order.getPostcode())
			.cutoffDate(order.getCutoffDate())
			.build());
		order.confirmShipment(shipment, order.getCutoffDate().atTime(14, 0));
		entityManager.flush();
		entityManager.clear();

		OrderResponse response = orderService.getOrder(orderId);

		assertThat(response.shipmentId()).isEqualTo(shipment.getId());
		assertThat(response.status()).isEqualTo(OrderStatus.CONFIRMED);
		assertThat(response.cutoffDate()).isEqualTo(order.getCutoffDate());
	}

	@Test
	@DisplayName("없는 주문이면 ORDER_NOT_FOUND")
	void getOrderNotFound() {
		assertThatThrownBy(() -> orderService.getOrder(999))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.ORDER_NOT_FOUND);
	}

	@Test
	@DisplayName("주문 내역은 같은 이메일의 주문만 최신순으로, 대표 상품과 나머지 상품 수를 담아 반환한다")
	void getOrders() {
		Product columbia = saveProduct(5000);
		Product brazil = productRepository.save(Product.builder().name("Brazil Serra").price(7000).build());
		Integer firstId = orderService.create(request(new Item(brazil.getId(), 1))).orderId();
		Integer secondId = orderService.create(
			request(new Item(columbia.getId(), 2), new Item(brazil.getId(), 1))).orderId();
		orderService.create(new OrderCreateRequest("Customer@example.com", "서울시 강남구 테헤란로 1", "06236",
			List.of(new Item(columbia.getId(), 1))));
		orderService.create(new OrderCreateRequest("other@example.com", "서울시 강남구 테헤란로 1", "06236",
			List.of(new Item(columbia.getId(), 1))));
		entityManager.flush();
		entityManager.clear();

		List<OrderHistoryResponse> responses = orderService.getOrders("customer@example.com");

		assertThat(responses)
			.extracting(OrderHistoryResponse::orderId, OrderHistoryResponse::representativeProductName,
				OrderHistoryResponse::otherItemCount, OrderHistoryResponse::totalPrice)
			.containsExactly(
				tuple(secondId, "Columbia Nariño", 1, 17000),
				tuple(firstId, "Brazil Serra", 0, 7000));
		OrderHistoryResponse latest = responses.get(0);
		assertThat(latest.address()).isEqualTo("서울시 강남구 테헤란로 1");
		assertThat(latest.status()).isEqualTo(OrderStatus.PENDING);
		assertThat(latest.createdAt()).isNotNull();
		assertThat(latest.cutoffDate()).isEqualTo(OrderCutoffCalculator.calculateCutoffDate(latest.createdAt()));
	}

	@Test
	@DisplayName("주문이 없는 이메일이면 빈 목록을 반환한다")
	void getOrdersEmpty() {
		assertThat(orderService.getOrders("nobody@example.com")).isEmpty();
	}

	@Test
	@DisplayName("주문 내역 조회 이메일 형식이 틀리면 INVALID_EMAIL")
	void getOrdersWithInvalidEmail() {
		assertThatThrownBy(() -> orderService.getOrders("abc"))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_EMAIL);
	}
}
