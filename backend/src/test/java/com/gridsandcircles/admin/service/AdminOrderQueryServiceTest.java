package com.gridsandcircles.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import com.gridsandcircles.admin.dto.AdminOrderDetailResponse;
import com.gridsandcircles.admin.dto.AdminOrderPageResponse;
import com.gridsandcircles.admin.dto.AdminOrderResponse;
import com.gridsandcircles.admin.dto.AdminOrderSearchCondition;
import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderLine;
import com.gridsandcircles.order.entity.OrderStatus;
import com.gridsandcircles.order.repository.OrderRepository;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;
import com.gridsandcircles.shipment.entity.Shipment;
import com.gridsandcircles.shipment.repository.ShipmentRepository;

import jakarta.persistence.EntityManagerFactory;

@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Import({AdminOrderQueryServiceTest.AuditingConfig.class, AdminOrderQueryService.class})
@ActiveProfiles("test")
class AdminOrderQueryServiceTest {

	@Autowired
	private AdminOrderQueryService adminOrderQueryService;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private ShipmentRepository shipmentRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@Autowired
	private TestDateTimeProvider dateTimeProvider;

	private final List<Product> products = new ArrayList<>();

	@BeforeEach
	void setUp() {
		dateTimeProvider.reset();
		products.add(saveProduct("Columbia Nariño", 5000));
		products.add(saveProduct("Brazil Serra", 6000));
		products.add(saveProduct("Ethiopia Yirgacheffe", 7000));
		products.add(saveProduct("Guatemala Antigua", 8000));
	}

	private Product saveProduct(String name, int price) {
		return productRepository.save(Product.builder().name(name).price(price).build());
	}

	private Order saveOrder(int index) {
		return orderRepository.save(Order.create(
			"customer" + index + "@example.com", "서울시 강남구 테헤란로 " + index, "06236",
			List.of(
				new OrderLine(products.get(index % products.size()), 1),
				new OrderLine(products.get((index + 1) % products.size()), 2))));
	}

	private Order saveOrderAt(int index, LocalDateTime createdAt) {
		dateTimeProvider.setNow(createdAt);
		return saveOrder(index);
	}

	private List<Order> saveOrders(int count) {
		List<Order> saved = IntStream.range(0, count).mapToObj(this::saveOrder).toList();
		flushAndClear();
		return saved;
	}

	private void flushAndClear() {
		entityManager.flush();
		entityManager.clear();
	}

	private List<Integer> idsDescending(List<Order> orders) {
		return orders.stream().map(Order::getId).sorted(Comparator.reverseOrder()).toList();
	}

	private AdminOrderPageResponse getOrders(int page) {
		return adminOrderQueryService.getOrders(page, new AdminOrderSearchCondition(null, null, null, null));
	}

	private List<Integer> searchIds(AdminOrderSearchCondition condition) {
		return adminOrderQueryService.getOrders(1, condition).orders().stream()
			.map(AdminOrderResponse::orderId)
			.toList();
	}

	private static AdminOrderSearchCondition keyword(String keyword) {
		return new AdminOrderSearchCondition(keyword, null, null, null);
	}

	private Shipment confirmShipment(Order order) {
		Shipment shipment = shipmentRepository.save(Shipment.builder()
			.email(order.getEmail()).address(order.getAddress()).postcode(order.getPostcode())
			.cutoffDate(order.getCutoffDate()).build());
		order.confirmShipment(shipment, order.getCutoffDate().atTime(14, 0));
		return shipment;
	}

	@Test
	@DisplayName("최신 주문부터 10건씩 조회하고 페이지 정보를 함께 반환한다")
	void getOrdersLatestFirst() {
		List<Integer> expectedIds = idsDescending(saveOrders(12));

		AdminOrderPageResponse first = getOrders(1);
		AdminOrderPageResponse second = getOrders(2);

		assertThat(first.orders()).extracting(AdminOrderResponse::orderId)
			.containsExactlyElementsOf(expectedIds.subList(0, 10));
		assertThat(second.orders()).extracting(AdminOrderResponse::orderId)
			.containsExactlyElementsOf(expectedIds.subList(10, 12));
		assertThat(first)
			.extracting(AdminOrderPageResponse::page, AdminOrderPageResponse::size,
				AdminOrderPageResponse::totalElements, AdminOrderPageResponse::totalPages)
			.containsExactly(1, 10, 12L, 2);
		assertThat(second.page()).isEqualTo(2);
	}

	@Test
	@DisplayName("주문 시각이 늦은 순으로 정렬하고, 같은 시각이면 주문 번호가 큰 순으로 정렬한다")
	void getOrdersSortedByCreatedAtThenId() {
		LocalDateTime ten = LocalDateTime.of(2026, 11, 30, 10, 0);
		Order firstAtTen = saveOrderAt(0, ten);
		Order atNine = saveOrderAt(1, ten.minusHours(1));
		Order secondAtTen = saveOrderAt(2, ten);
		flushAndClear();

		AdminOrderPageResponse response = getOrders(1);

		assertThat(response.orders()).extracting(AdminOrderResponse::orderId)
			.containsExactly(secondAtTen.getId(), firstAtTen.getId(), atNine.getId());
	}

	@Test
	@DisplayName("삭제된 상품이 담긴 주문도 주문 상품의 상품명과 수량을 보여 준다")
	void getOrdersWithDeletedProduct() {
		saveOrders(1);
		productRepository.findById(products.get(0).getId()).orElseThrow().delete();
		flushAndClear();

		AdminOrderResponse order = getOrders(1).orders().get(0);

		assertThat(order.items())
			.extracting(AdminOrderResponse.Item::productName, AdminOrderResponse.Item::quantity)
			.containsExactlyInAnyOrder(tuple("Columbia Nariño", 1), tuple("Brazil Serra", 2));
	}

	@Test
	@DisplayName("마지막 페이지를 넘으면 빈 목록과 페이지 정보를 반환한다")
	void getOrdersBeyondLastPage() {
		saveOrders(3);

		AdminOrderPageResponse response = getOrders(5);

		assertThat(response.orders()).isEmpty();
		assertThat(response)
			.extracting(AdminOrderPageResponse::page, AdminOrderPageResponse::totalElements,
				AdminOrderPageResponse::totalPages)
			.containsExactly(5, 3L, 1);
	}

	@Test
	@DisplayName("페이지가 1보다 작으면 40006 예외가 발생한다")
	void getOrdersWithPageBelowOne() {
		assertThatThrownBy(() -> getOrders(0))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_PAGE_REQUEST);
	}

	@Test
	@DisplayName("조회할 수 있는 가장 큰 페이지까지는 빈 목록을 반환하고, 그보다 크면 40006 예외가 발생한다")
	void getOrdersWithTooLargePage() {
		assertThat(getOrders(AdminOrderQueryService.MAX_PAGE).orders()).isEmpty();

		assertThatThrownBy(() -> getOrders(AdminOrderQueryService.MAX_PAGE + 1))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_PAGE_REQUEST);
	}

	@Test
	@DisplayName("한 페이지를 조회할 때 SQL은 주문, 개수, 주문 상품, 상품 4번만 실행된다 (N+1 방지)")
	void getOrdersWithoutNPlusOne() {
		saveOrders(12);
		Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
		statistics.clear();

		AdminOrderPageResponse response = getOrders(1);

		assertThat(response.orders()).hasSize(10)
			.allSatisfy(order -> assertThat(order.items()).hasSize(2));
		assertThat(statistics.getPrepareStatementCount()).isEqualTo(4);
	}

	@Test
	@DisplayName("주문 상세는 주문 상품의 상품 번호, 상품명, 수량, 주문 단가를 보여 주고 삭제된 상품도 포함한다")
	void getOrderDetail() {
		Order saved = saveOrderAt(0, LocalDateTime.of(2026, 11, 30, 10, 0));
		flushAndClear();
		productRepository.findById(products.get(0).getId()).orElseThrow().delete();
		flushAndClear();

		AdminOrderDetailResponse response = adminOrderQueryService.getOrder(saved.getId());

		assertThat(response)
			.extracting(AdminOrderDetailResponse::orderId, AdminOrderDetailResponse::email,
				AdminOrderDetailResponse::status, AdminOrderDetailResponse::totalPrice,
				AdminOrderDetailResponse::shipmentId, AdminOrderDetailResponse::cutoffDate)
			.containsExactly(saved.getId(), "customer0@example.com",
				OrderStatus.PENDING, 17000, null, LocalDate.of(2026, 11, 30));
		assertThat(response.items())
			.extracting(AdminOrderDetailResponse.Item::productId, AdminOrderDetailResponse.Item::productName,
				AdminOrderDetailResponse.Item::quantity, AdminOrderDetailResponse.Item::unitPrice)
			.containsExactlyInAnyOrder(
				tuple(products.get(0).getId(), "Columbia Nariño", 1, 5000),
				tuple(products.get(1).getId(), "Brazil Serra", 2, 6000));
	}

	@Test
	@DisplayName("배송으로 집계된 주문은 목록과 상세에서 배송 번호와 배송 완료 상태를 보여 준다")
	void getOrderWithShipment() {
		Order saved = saveOrderAt(0, LocalDateTime.of(2026, 11, 30, 10, 0));
		Shipment shipment = confirmShipment(saved);
		flushAndClear();

		AdminOrderResponse listed = getOrders(1).orders().get(0);
		AdminOrderDetailResponse detail = adminOrderQueryService.getOrder(saved.getId());

		assertThat(listed)
			.extracting(AdminOrderResponse::shipmentId, AdminOrderResponse::status)
			.containsExactly(shipment.getId(), OrderStatus.CONFIRMED);
		assertThat(detail)
			.extracting(AdminOrderDetailResponse::shipmentId, AdminOrderDetailResponse::status)
			.containsExactly(shipment.getId(), OrderStatus.CONFIRMED);
	}

	@Test
	@DisplayName("없는 주문의 상세를 조회하면 40402 예외가 발생한다")
	void getOrderDetailNotFound() {
		assertThatThrownBy(() -> adminOrderQueryService.getOrder(999))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.ORDER_NOT_FOUND);
	}

	@Test
	@DisplayName("검색어가 이메일 일부와 맞으면 대소문자와 상관없이 찾는다")
	void searchByEmail() {
		List<Order> saved = saveOrders(3);

		assertThat(searchIds(keyword("CUSTOMER1@"))).containsExactly(saved.get(1).getId());
	}

	@Test
	@DisplayName("검색어가 상품명 일부와 맞으면 찾고, 여러 상품이 맞아도 주문은 한 번만 나온다")
	void searchByProductName() {
		List<Order> saved = saveOrders(4);

		assertThat(searchIds(keyword("brazil")))
			.containsExactly(saved.get(1).getId(), saved.get(0).getId());
		AdminOrderPageResponse allMatched = adminOrderQueryService.getOrders(1, keyword("i"));
		assertThat(allMatched.orders()).hasSize(4);
		assertThat(allMatched.totalElements()).isEqualTo(4);
	}

	@Test
	@DisplayName("검색어가 숫자면 주문번호가 같은 주문도 찾는다")
	void searchByOrderId() {
		Order target = saveOrders(3).get(2);

		assertThat(searchIds(keyword(String.valueOf(target.getId())))).contains(target.getId());
		assertThat(searchIds(keyword("#" + target.getId()))).contains(target.getId());
	}

	@Test
	@DisplayName("검색어의 %와 _는 글자 그대로 찾는다")
	void searchKeywordWithLikeWildcards() {
		saveOrders(3);
		Product percentProduct = saveProduct("100% Arabica", 9000);
		Order percentOrder = orderRepository.save(Order.create(
			"percent@example.com", "서울시 강남구 테헤란로 9", "06236", List.of(new OrderLine(percentProduct, 1))));
		flushAndClear();

		assertThat(searchIds(keyword("%"))).containsExactly(percentOrder.getId());
		assertThat(searchIds(keyword("_"))).isEmpty();
	}

	@Test
	@DisplayName("상태로 거르고, 검색어와 함께 쓰면 둘 다 맞는 주문만 찾는다")
	void searchByStatus() {
		Order pending = saveOrderAt(0, LocalDateTime.of(2026, 11, 30, 10, 0));
		Order confirmed = saveOrderAt(1, LocalDateTime.of(2026, 11, 30, 11, 0));
		confirmShipment(confirmed);
		flushAndClear();

		assertThat(searchIds(new AdminOrderSearchCondition(null, OrderStatus.CONFIRMED, null, null)))
			.containsExactly(confirmed.getId());
		assertThat(searchIds(new AdminOrderSearchCondition("brazil", OrderStatus.PENDING, null, null)))
			.containsExactly(pending.getId());
	}

	@Test
	@DisplayName("주문일 범위는 시작일 0시부터 종료일 끝까지 포함하고, 한쪽만 주면 그쪽만 제한한다")
	void searchByCreatedDate() {
		Order dayBefore = saveOrderAt(0, LocalDateTime.of(2026, 11, 29, 23, 59));
		Order startOfDay = saveOrderAt(1, LocalDateTime.of(2026, 11, 30, 0, 0));
		Order endOfDay = saveOrderAt(2, LocalDateTime.of(2026, 11, 30, 23, 59, 59));
		Order dayAfter = saveOrderAt(3, LocalDateTime.of(2026, 12, 1, 0, 0));
		flushAndClear();
		LocalDate day = LocalDate.of(2026, 11, 30);

		assertThat(searchIds(new AdminOrderSearchCondition(null, null, day, day)))
			.containsExactly(endOfDay.getId(), startOfDay.getId());
		assertThat(searchIds(new AdminOrderSearchCondition(null, null, day, null)))
			.containsExactly(dayAfter.getId(), endOfDay.getId(), startOfDay.getId());
		assertThat(searchIds(new AdminOrderSearchCondition(null, null, null, day)))
			.containsExactly(endOfDay.getId(), startOfDay.getId(), dayBefore.getId());
	}

	@TestConfiguration(proxyBeanMethods = false)
	@EnableJpaAuditing(dateTimeProviderRef = "adminOrderTestDateTimeProvider")
	static class AuditingConfig {

		@Bean
		TestDateTimeProvider adminOrderTestDateTimeProvider() {
			return new TestDateTimeProvider();
		}
	}

	static class TestDateTimeProvider implements DateTimeProvider {

		private LocalDateTime fixedNow;

		void setNow(LocalDateTime now) {
			this.fixedNow = now;
		}

		void reset() {
			this.fixedNow = null;
		}

		@Override
		public Optional<TemporalAccessor> getNow() {
			return Optional.of(fixedNow == null ? LocalDateTime.now() : fixedNow);
		}
	}
}
