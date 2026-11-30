package com.gridsandcircles.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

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

import com.gridsandcircles.admin.dto.AdminOrderPageResponse;
import com.gridsandcircles.admin.dto.AdminOrderResponse;
import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderLine;
import com.gridsandcircles.order.repository.OrderRepository;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;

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

	@Test
	@DisplayName("최신 주문부터 10건씩 조회하고 페이지 정보를 함께 반환한다")
	void getOrdersLatestFirst() {
		List<Integer> expectedIds = idsDescending(saveOrders(12));

		AdminOrderPageResponse first = adminOrderQueryService.getOrders(1);
		AdminOrderPageResponse second = adminOrderQueryService.getOrders(2);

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

		AdminOrderPageResponse response = adminOrderQueryService.getOrders(1);

		assertThat(response.orders()).extracting(AdminOrderResponse::orderId)
			.containsExactly(secondAtTen.getId(), firstAtTen.getId(), atNine.getId());
	}

	@Test
	@DisplayName("삭제된 상품이 담긴 주문도 주문 상품의 상품명과 수량을 보여 준다")
	void getOrdersWithDeletedProduct() {
		saveOrders(1);
		productRepository.findById(products.get(0).getId()).orElseThrow().delete();
		flushAndClear();

		AdminOrderResponse order = adminOrderQueryService.getOrders(1).orders().get(0);

		assertThat(order.items())
			.extracting(AdminOrderResponse.Item::productName, AdminOrderResponse.Item::quantity)
			.containsExactlyInAnyOrder(tuple("Columbia Nariño", 1), tuple("Brazil Serra", 2));
	}

	@Test
	@DisplayName("마지막 페이지를 넘으면 빈 목록과 페이지 정보를 반환한다")
	void getOrdersBeyondLastPage() {
		saveOrders(3);

		AdminOrderPageResponse response = adminOrderQueryService.getOrders(5);

		assertThat(response.orders()).isEmpty();
		assertThat(response)
			.extracting(AdminOrderPageResponse::page, AdminOrderPageResponse::totalElements,
				AdminOrderPageResponse::totalPages)
			.containsExactly(5, 3L, 1);
	}

	@Test
	@DisplayName("페이지가 1보다 작으면 40006 예외가 발생한다")
	void getOrdersWithPageBelowOne() {
		assertThatThrownBy(() -> adminOrderQueryService.getOrders(0))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_PAGE_REQUEST);
	}

	@Test
	@DisplayName("조회할 수 있는 가장 큰 페이지까지는 빈 목록을 반환하고, 그보다 크면 40006 예외가 발생한다")
	void getOrdersWithTooLargePage() {
		assertThat(adminOrderQueryService.getOrders(AdminOrderQueryService.MAX_PAGE).orders()).isEmpty();

		assertThatThrownBy(() -> adminOrderQueryService.getOrders(AdminOrderQueryService.MAX_PAGE + 1))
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

		AdminOrderPageResponse response = adminOrderQueryService.getOrders(1);

		assertThat(response.orders()).hasSize(10)
			.allSatisfy(order -> assertThat(order.items()).hasSize(2));
		assertThat(statistics.getPrepareStatementCount()).isEqualTo(4);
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
