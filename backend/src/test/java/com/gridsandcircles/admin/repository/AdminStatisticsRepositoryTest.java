package com.gridsandcircles.admin.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAccessor;
import java.util.List;
import java.util.Optional;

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

import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderLine;
import com.gridsandcircles.order.entity.OrderStatus;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.shipment.entity.Shipment;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:pork41_statistics;MODE=MySQL;DB_CLOSE_DELAY=-1")
@Import(AdminStatisticsRepositoryTest.AuditingConfig.class)
@ActiveProfiles("test")
class AdminStatisticsRepositoryTest {

	private static final LocalDate DAY = LocalDate.of(2026, 11, 30);

	@Autowired
	private AdminStatisticsRepository adminStatisticsRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private TestDateTimeProvider dateTimeProvider;

	@BeforeEach
	void setUp() {
		dateTimeProvider.setNow(DAY.atTime(12, 0));
	}

	@Test
	@DisplayName("주문 접수일별 매출과 주문 건수를 날짜 오름차순으로 집계한다")
	void findDailySalesGroupedByDate() {
		Product product = saveProduct("Coffee", 5000);

		saveOrder(DAY.plusDays(2).atTime(10, 0), new OrderLine(product, 3));
		saveOrder(DAY.atTime(11, 0), new OrderLine(product, 1));
		saveOrder(DAY.atTime(13, 0), new OrderLine(product, 2));

		assertThat(findDailySales(DAY, DAY.plusDays(2)))
			.extracting(
				DailySalesProjection::getSalesDate,
				DailySalesProjection::getSales,
				DailySalesProjection::getOrderCount)
			.containsExactly(
				tuple(DAY, 15000L, 2L),
				tuple(DAY.plusDays(2), 15000L, 1L));
	}

	@Test
	@DisplayName("시작일 자정은 포함하고 종료일 다음 날 자정은 제외한다")
	void findDailySalesWithinDateBoundary() {
		Product product = saveProduct("Coffee", 5000);

		saveOrder(DAY.atStartOfDay().minusNanos(1000), new OrderLine(product, 1));
		saveOrder(DAY.atStartOfDay(), new OrderLine(product, 1));
		saveOrder(DAY.plusDays(1).atStartOfDay().minusNanos(1000), new OrderLine(product, 1));
		saveOrder(DAY.plusDays(1).atStartOfDay(), new OrderLine(product, 1));

		assertThat(findDailySales(DAY, DAY))
			.extracting(
				DailySalesProjection::getSalesDate,
				DailySalesProjection::getSales,
				DailySalesProjection::getOrderCount)
			.containsExactly(tuple(DAY, 10000L, 2L));
	}

	@Test
	@DisplayName("오후 2시 전후 주문은 배송 마감일이 달라도 같은 접수일 매출에 포함한다")
	void findDailySalesRegardlessOfCutoffDate() {
		Product product = saveProduct("Coffee", 5000);

		Order before = saveOrder(DAY.atTime(13, 59, 59), new OrderLine(product, 1));
		Order after = saveOrder(DAY.atTime(14, 0), new OrderLine(product, 2));

		assertThat(before.getCutoffDate()).isEqualTo(DAY);
		assertThat(after.getCutoffDate()).isEqualTo(DAY.plusDays(1));

		assertThat(findDailySales(DAY, DAY))
			.extracting(
				DailySalesProjection::getSalesDate,
				DailySalesProjection::getSales,
				DailySalesProjection::getOrderCount)
			.containsExactly(tuple(DAY, 15000L, 2L));
	}

	@Test
	@DisplayName("접수 및 집계 확정 주문은 포함하고 취소 주문은 제외한다")
	void findDailySalesExcludingCanceledOrders() {
		Product product = saveProduct("Coffee", 5000);

		saveOrder(DAY.atTime(10, 0), new OrderLine(product, 1));

		Order confirmed = saveOrder(DAY.atTime(11, 0), new OrderLine(product, 2));
		confirmShipment(confirmed);

		Order canceled = saveOrder(DAY.atTime(12, 0), new OrderLine(product, 3));
		cancelOrderForTest(canceled);

		assertThat(findDailySales(DAY, DAY))
			.extracting(
				DailySalesProjection::getSalesDate,
				DailySalesProjection::getSales,
				DailySalesProjection::getOrderCount)
			.containsExactly(tuple(DAY, 15000L, 2L));
	}

	@Test
	@DisplayName("여러 상품을 포함한 주문과 금액이 같은 주문도 각각 한 번씩 집계한다")
	void findDailySalesWithoutDuplicateAggregation() {
		Product first = saveProduct("Coffee A", 5000);
		Product second = saveProduct("Coffee B", 5000);

		saveOrder(DAY.atTime(10, 0), new OrderLine(first, 1), new OrderLine(second, 1));
		saveOrder(DAY.atTime(11, 0), new OrderLine(first, 2));

		assertThat(findDailySales(DAY, DAY))
			.extracting(
				DailySalesProjection::getSales,
				DailySalesProjection::getOrderCount)
			.containsExactly(tuple(20000L, 2L));
	}

	@Test
	@DisplayName("상품 가격이 변경되거나 상품이 삭제되어도 주문 당시 매출을 유지한다")
	void findDailySalesUsingOrderPrice() {
		Product product = saveProduct("Coffee", 5000);

		saveOrder(DAY.atTime(10, 0), new OrderLine(product, 2));

		product.update("Coffee", 8000, null, null);
		product.delete();

		assertThat(findDailySales(DAY, DAY))
			.extracting(
				DailySalesProjection::getSales,
				DailySalesProjection::getOrderCount)
			.containsExactly(tuple(10000L, 1L));
	}

	@Test
	@DisplayName("매출 합계가 Integer 최대값을 초과해도 Long 타입으로 반환한다")
	void findDailySalesWithLargeAmount() {
		Product product = saveProduct("Expensive coffee", 1500000000);

		saveOrder(DAY.atTime(10, 0), new OrderLine(product, 1));
		saveOrder(DAY.atTime(11, 0), new OrderLine(product, 1));

		List<DailySalesProjection> result = findDailySales(DAY, DAY);

		assertThat(result).hasSize(1);
		assertThat(result.get(0).getSales()).isEqualTo(3000000000L);
		assertThat(result.get(0).getOrderCount()).isEqualTo(2L);
	}

	@Test
	@DisplayName("조회 기간에 주문이 없으면 빈 목록을 반환한다")
	void findDailySalesWithoutOrders() {
		Product product = saveProduct("Coffee", 5000);

		saveOrder(DAY.minusDays(1).atTime(10, 0), new OrderLine(product, 1));

		assertThat(findDailySales(DAY, DAY)).isEmpty();
	}

	@Test
	@DisplayName("취소된 주문만 존재하면 빈 목록을 반환한다")
	void findDailySalesWithOnlyCanceledOrders() {
		Product product = saveProduct("Coffee", 5000);

		Order canceled = saveOrder(DAY.atTime(10, 0), new OrderLine(product, 1));
		cancelOrderForTest(canceled);

		assertThat(findDailySales(DAY, DAY)).isEmpty();
	}

	private Product saveProduct(String name, int price) {
		return entityManager.persistAndFlush(
			Product.builder().name(name).price(price).build());
	}

	private Order saveOrder(LocalDateTime createdAt, OrderLine... orderLines) {
		dateTimeProvider.setNow(createdAt);

		return entityManager.persistAndFlush(Order.create(
			"customer@example.com",
			"서울시 강남구 테헤란로 1",
			"06236",
			List.of(orderLines)));
	}

	private void confirmShipment(Order order) {
		Shipment shipment = entityManager.persistAndFlush(
			Shipment.builder()
				.email(order.getEmail())
				.address(order.getAddress())
				.postcode(order.getPostcode())
				.cutoffDate(order.getCutoffDate())
				.build());

		order.confirmShipment(shipment, order.getCutoffDate().atTime(14, 0));
	}

	private void cancelOrderForTest(Order order) {
		entityManager.flush();

		// 현재 Order에 취소 메서드가 없어 테스트 DB에서만 취소 상태를 준비한다.
		int updatedRows = entityManager.getEntityManager()
			.createQuery("UPDATE Order o SET o.status = :status WHERE o.id = :id")
			.setParameter("status", OrderStatus.CANCELED)
			.setParameter("id", order.getId())
			.executeUpdate();

		assertThat(updatedRows).isEqualTo(1);

		entityManager.clear();
	}

	private List<DailySalesProjection> findDailySales(LocalDate startDate, LocalDate endDate) {
		entityManager.flush();
		entityManager.clear();

		return adminStatisticsRepository.findDailySales(
			startDate.atStartOfDay(),
			endDate.plusDays(1).atStartOfDay());
	}

	@TestConfiguration(proxyBeanMethods = false)
	@EnableJpaAuditing(dateTimeProviderRef = "statisticsTestDateTimeProvider")
	static class AuditingConfig {

		@Bean
		TestDateTimeProvider statisticsTestDateTimeProvider() {
			return new TestDateTimeProvider();
		}
	}

	static class TestDateTimeProvider implements DateTimeProvider {

		private LocalDateTime fixedNow = DAY.atStartOfDay();

		void setNow(LocalDateTime now) {
			this.fixedNow = now;
		}

		@Override
		public Optional<TemporalAccessor> getNow() {
			return Optional.of(fixedNow);
		}
	}
}
