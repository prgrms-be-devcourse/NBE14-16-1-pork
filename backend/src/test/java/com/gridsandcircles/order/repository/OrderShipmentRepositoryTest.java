package com.gridsandcircles.order.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAccessor;
import java.util.List;
import java.util.Optional;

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

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderLine;
import com.gridsandcircles.order.entity.OrderStatus;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;
import com.gridsandcircles.shipment.entity.Shipment;
import com.gridsandcircles.shipment.repository.ShipmentRepository;

@DataJpaTest
@Import(OrderShipmentRepositoryTest.AuditingConfig.class)
@ActiveProfiles("test")
class OrderShipmentRepositoryTest {

	private static final LocalDate CUTOFF_DATE = LocalDate.of(2026, 11, 30);
	private static final String EMAIL = "customer@example.com";
	private static final String ADDRESS = "서울시 강남구 테헤란로 1";
	private static final String POSTCODE = "06236";

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private ShipmentRepository shipmentRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private TestDateTimeProvider dateTimeProvider;

	@Test
	@DisplayName("주문 접수 시각에 따라 집계일이 저장된다")
	void saveCutoffDateByOrderTime() {
		Product product = saveProduct();

		Order before = saveOrder(
			product, CUTOFF_DATE.atTime(13, 59, 59));

		Order exact = saveOrder(
			product, CUTOFF_DATE.atTime(14, 0));

		entityManager.clear();

		Order foundBefore = orderRepository
			.findById(before.getId()).orElseThrow();

		Order foundExact = orderRepository
			.findById(exact.getId()).orElseThrow();

		assertThat(foundBefore.getCreatedAt())
			.isEqualTo(CUTOFF_DATE.atTime(13, 59, 59));

		assertThat(foundBefore.getCutoffDate())
			.isEqualTo(CUTOFF_DATE);

		assertThat(foundExact.getCutoffDate())
			.isEqualTo(CUTOFF_DATE.plusDays(1));

		assertThat(foundBefore.getStatus())
			.isEqualTo(OrderStatus.PENDING);

		assertThat(foundBefore.getShipment()).isNull();
	}

	@Test
	@DisplayName("해당 집계일의 미연결 PENDING 주문만 조회한다")
	void findOrdersForShipment() {
		Product product = saveProduct();

		Order first = saveOrder(
			product, CUTOFF_DATE.minusDays(1).atTime(14, 0));

		Order second = saveOrder(
			product, CUTOFF_DATE.atTime(13, 59, 59));

		Order canceled = saveOrder(
			product, CUTOFF_DATE.atTime(10, 0));

		Order confirmed = saveOrder(
			product, CUTOFF_DATE.atTime(11, 0));

		Order alreadyLinked = saveOrder(
			product, CUTOFF_DATE.atTime(12, 0));

		saveOrder(product, CUTOFF_DATE.atTime(14, 0));
		saveOrder(product, CUTOFF_DATE.minusDays(1).atTime(13, 0));

		dateTimeProvider.setNow(CUTOFF_DATE.atTime(14, 0));
		Shipment shipment = saveShipment();

		confirmed.confirmShipment(
			shipment, CUTOFF_DATE.atTime(14, 0));

		entityManager.flush();

		// 주문 취소 메서드 구현 전이므로 테스트 데이터만 직접 변경한다.
		entityManager.getEntityManager()
			.createNativeQuery(
				"UPDATE orders SET status = 'CANCELED' WHERE order_id = :id")
			.setParameter("id", canceled.getId())
			.executeUpdate();

		// PENDING이어도 배송이 이미 연결된 주문은 제외해야 한다.
		entityManager.getEntityManager()
			.createNativeQuery(
				"UPDATE orders SET shipment_id = :shipmentId WHERE order_id = :id")
			.setParameter("shipmentId", shipment.getId())
			.setParameter("id", alreadyLinked.getId())
			.executeUpdate();

		entityManager.clear();

		List<Order> result = orderRepository
			.findAllByCutoffDateAndStatusAndShipmentIsNullOrderByIdAsc(
				CUTOFF_DATE, OrderStatus.PENDING);

		assertThat(result)
			.extracting(Order::getId)
			.containsExactly(first.getId(), second.getId());
	}

	@Test
	@DisplayName("배송 연결 시 주문 상태와 배송 외래키가 함께 변경된다")
	void confirmShipment() {
		Product product = saveProduct();

		Order order = saveOrder(
			product, CUTOFF_DATE.atTime(13, 0));

		LocalDateTime now = CUTOFF_DATE.atTime(14, 0);
		dateTimeProvider.setNow(now);

		Shipment shipment = saveShipment();

		order.confirmShipment(shipment, now);

		entityManager.flush();
		entityManager.clear();

		Order found = orderRepository
			.findById(order.getId()).orElseThrow();

		assertThat(found.getStatus())
			.isEqualTo(OrderStatus.CONFIRMED);

		assertThat(found.getShipment().getId())
			.isEqualTo(shipment.getId());

		assertThat(found.getCutoffDate())
			.isEqualTo(CUTOFF_DATE);

		assertThatThrownBy(
			() -> found.confirmShipment(shipment, now))
			.isInstanceOfSatisfying(
				BusinessException.class,
				e -> assertThat(e.getErrorCode())
					.isEqualTo(ErrorCode.INVALID_ORDER_STATUS));
	}

	@Test
	@DisplayName("집계 마감 전에는 주문을 배송에 연결할 수 없다")
	void rejectBeforeCutoff() {
		Product product = saveProduct();

		Order order = saveOrder(
			product, CUTOFF_DATE.atTime(13, 0));

		Shipment shipment = saveShipment();

		assertThatThrownBy(() -> order.confirmShipment(
			shipment, CUTOFF_DATE.atTime(13, 59, 59)))
			.isInstanceOf(BusinessException.class);

		assertThat(order.getStatus())
			.isEqualTo(OrderStatus.PENDING);

		assertThat(order.getShipment()).isNull();
	}

	@Test
	@DisplayName("배송지가 다른 배송 그룹에는 주문을 연결할 수 없다")
	void rejectDifferentShipmentGroup() {
		Product product = saveProduct();

		Order order = saveOrder(
			product, CUTOFF_DATE.atTime(13, 0));

		Shipment shipment = shipmentRepository.saveAndFlush(
			Shipment.builder()
				.email(EMAIL)
				.address("서울시 강서구 다른 배송지")
				.postcode(POSTCODE)
				.cutoffDate(CUTOFF_DATE)
				.build());

		assertThatThrownBy(() -> order.confirmShipment(
			shipment, CUTOFF_DATE.atTime(14, 0)))
			.isInstanceOfSatisfying(
				BusinessException.class,
				e -> assertThat(e.getErrorCode())
					.isEqualTo(ErrorCode.INVALID_REQUEST));

		assertThat(order.getShipment()).isNull();
		assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
	}

	@Test
	@DisplayName("집계 대상 주문이 없으면 빈 목록을 반환한다")
	void findEmptyOrders() {
		List<Order> result = orderRepository
			.findAllByCutoffDateAndStatusAndShipmentIsNullOrderByIdAsc(
				CUTOFF_DATE, OrderStatus.PENDING);

		assertThat(result).isEmpty();
	}

	@Test
	@DisplayName("과거 및 당일의 미집계 주문 마감일만 중복 없이 조회한다")
	void findPendingCutoffDates() {
		Product product = saveProduct();

		saveOrder(product, CUTOFF_DATE.minusDays(2).atTime(13, 0));
		saveOrder(product, CUTOFF_DATE.atTime(10, 0));
		saveOrder(product, CUTOFF_DATE.atTime(11, 0));
		saveOrder(product, CUTOFF_DATE.atTime(14, 0));

		Order canceled = saveOrder(
			product, CUTOFF_DATE.minusDays(1).atTime(13, 0));

		Order confirmed = saveOrder(
			product, CUTOFF_DATE.minusDays(3).atTime(13, 0));

		LocalDateTime now = CUTOFF_DATE.atTime(14, 0);
		dateTimeProvider.setNow(now);

		Shipment shipment = shipmentRepository.saveAndFlush(
			Shipment.builder()
				.email(EMAIL)
				.address(ADDRESS)
				.postcode(POSTCODE)
				.cutoffDate(confirmed.getCutoffDate())
				.build());

		confirmed.confirmShipment(shipment, now);

		entityManager.flush();

		entityManager.getEntityManager()
			.createNativeQuery(
				"UPDATE orders SET status = 'CANCELED' WHERE order_id = :id")
			.setParameter("id", canceled.getId())
			.executeUpdate();

		entityManager.clear();

		List<LocalDate> result = orderRepository
			.findDistinctCutoffDatesUpTo(CUTOFF_DATE, OrderStatus.PENDING);

		assertThat(result).containsExactly(
			CUTOFF_DATE.minusDays(2), CUTOFF_DATE);
	}

	@Test
	@DisplayName("마감된 미집계 주문이 없으면 빈 날짜 목록을 반환한다")
	void findEmptyPendingCutoffDates() {
		Product product = saveProduct();
		saveOrder(product, CUTOFF_DATE.atTime(14, 0));

		List<LocalDate> result = orderRepository
			.findDistinctCutoffDatesUpTo(CUTOFF_DATE, OrderStatus.PENDING);

		assertThat(result).isEmpty();
	}

	private Product saveProduct() {
		return productRepository.saveAndFlush(
			Product.builder()
				.name("Columbia Narino")
				.price(5000)
				.build());
	}

	private Order saveOrder(Product product, LocalDateTime orderedAt) {
		dateTimeProvider.setNow(orderedAt);

		Order order = Order.create(
			EMAIL,
			ADDRESS,
			POSTCODE,
			List.of(new OrderLine(product, 1)));

		return orderRepository.saveAndFlush(order);
	}

	private Shipment saveShipment() {
		return shipmentRepository.saveAndFlush(
			Shipment.builder()
				.email(EMAIL)
				.address(ADDRESS)
				.postcode(POSTCODE)
				.cutoffDate(CUTOFF_DATE)
				.build());
	}

	@TestConfiguration(proxyBeanMethods = false)
	@EnableJpaAuditing(
		dateTimeProviderRef = "orderShipmentTestDateTimeProvider")
	static class AuditingConfig {

		@Bean
		TestDateTimeProvider orderShipmentTestDateTimeProvider() {
			return new TestDateTimeProvider();
		}
	}

	static class TestDateTimeProvider implements DateTimeProvider {

		private LocalDateTime now = CUTOFF_DATE.atTime(14, 0);

		void setNow(LocalDateTime now) {
			this.now = now;
		}

		@Override
		public Optional<TemporalAccessor> getNow() {
			return Optional.of(now);
		}
	}
}
