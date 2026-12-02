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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderLine;
import com.gridsandcircles.order.entity.OrderStatus;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.shipment.entity.Shipment;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:pork42_top_products;MODE=MySQL;DB_CLOSE_DELAY=-1")
@Import(AdminTopProductRepositoryTest.AuditingConfig.class)
@ActiveProfiles("test")
class AdminTopProductRepositoryTest {

	private static final LocalDate DAY = LocalDate.of(2026, 11, 30);

	@Autowired
	private AdminTopProductRepository adminTopProductRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private TestDateTimeProvider dateTimeProvider;

	@BeforeEach
	void setUp() {
		dateTimeProvider.setNow(DAY.atTime(12, 0));
	}

	@Test
	@DisplayName("여러 주문의 동일 상품 수량을 합산하고 매출이 아닌 판매 수량으로 정렬한다")
	void findTopProductsByTotalQuantity() {
		Product first = saveProduct("Coffee A", 1000);
		Product second = saveProduct("Coffee B", 10000);

		saveOrder(DAY.atTime(10, 0),
			new OrderLine(first, 2), new OrderLine(first, 1), new OrderLine(second, 1));
		saveOrder(DAY.atTime(11, 0), new OrderLine(first, 4));
		saveOrder(DAY.atTime(12, 0), new OrderLine(second, 2));

		assertThat(findTopProducts(DAY, DAY))
			.extracting(TopProductProjection::getProductId, TopProductProjection::getProductName,
				TopProductProjection::getTotalQuantity)
			.containsExactly(
				tuple(first.getId(), "Coffee A", 7L),
				tuple(second.getId(), "Coffee B", 3L));
	}

	@Test
	@DisplayName("판매 수량 상위 세 상품만 조회하고 동률일 때 상품 ID 오름차순으로 정렬한다")
	void findTopThreeProductsWithQuantityTie() {
		Product first = saveProduct("Coffee A", 1000);
		Product second = saveProduct("Coffee B", 1000);
		Product third = saveProduct("Coffee C", 1000);
		Product fourth = saveProduct("Coffee D", 1000);
		Product fifth = saveProduct("Coffee E", 1000);

		saveOrder(DAY.atTime(10, 0), new OrderLine(first, 2), new OrderLine(second, 9),
			new OrderLine(third, 5), new OrderLine(fourth, 5), new OrderLine(fifth, 5));

		assertThat(findTopProducts(DAY, DAY))
			.extracting(TopProductProjection::getProductId, TopProductProjection::getTotalQuantity)
			.containsExactly(
				tuple(second.getId(), 9L),
				tuple(third.getId(), 5L),
				tuple(fourth.getId(), 5L));
	}

	@Test
	@DisplayName("시작일 자정과 종료일 마지막 순간을 포함하고 조회 범위 밖 주문은 제외한다")
	void findTopProductsWithinDateBoundary() {
		Product product = saveProduct("Coffee", 1000);
		LocalDate endDate = DAY.plusDays(1);

		saveOrder(DAY.atStartOfDay().minusNanos(1000), new OrderLine(product, 100));
		saveOrder(DAY.atStartOfDay(), new OrderLine(product, 2));
		saveOrder(endDate.plusDays(1).atStartOfDay().minusNanos(1000), new OrderLine(product, 3));
		saveOrder(endDate.plusDays(1).atStartOfDay(), new OrderLine(product, 200));

		assertThat(findTopProducts(DAY, endDate))
			.extracting(TopProductProjection::getProductId, TopProductProjection::getTotalQuantity)
			.containsExactly(tuple(product.getId(), 5L));
	}

	@Test
	@DisplayName("오후 2시 전후 주문의 배송 집계일이 달라도 같은 주문 접수일에 포함한다")
	void findTopProductsRegardlessOfCutoffDate() {
		Product product = saveProduct("Coffee", 1000);

		Order early = saveOrder(DAY.atTime(13, 59, 59), new OrderLine(product, 2));
		Order late = saveOrder(DAY.atTime(14, 0), new OrderLine(product, 4));

		assertThat(early.getCutoffDate()).isEqualTo(DAY);
		assertThat(late.getCutoffDate()).isEqualTo(DAY.plusDays(1));

		assertThat(findTopProducts(DAY, DAY))
			.extracting(TopProductProjection::getTotalQuantity)
			.containsExactly(6L);
	}

	@Test
	@DisplayName("접수 및 집계 확정 주문을 포함하고 취소된 주문의 판매 수량은 제외한다")
	void findTopProductsExcludingCanceledOrders() {
		Product valid = saveProduct("Coffee", 1000);
		Product canceledOnly = saveProduct("Canceled coffee", 1000);

		saveOrder(DAY.atTime(10, 0), new OrderLine(valid, 2));

		Order confirmed = saveOrder(DAY.atTime(11, 0), new OrderLine(valid, 3));
		confirmShipment(confirmed);

		Order canceled = saveOrder(DAY.atTime(12, 0),
			new OrderLine(valid, 100), new OrderLine(canceledOnly, 50));
		cancelOrderForTest(canceled);

		assertThat(findTopProducts(DAY, DAY))
			.extracting(TopProductProjection::getProductId, TopProductProjection::getTotalQuantity)
			.containsExactly(tuple(valid.getId(), 5L));
	}

	@Test
	@DisplayName("상품명이 변경되거나 논리 삭제된 상품도 기존 판매 이력은 유지한다")
	void findTopProductsIncludingDeletedProduct() {
		Product product = saveProduct("Original coffee", 1000);

		saveOrder(DAY.atTime(10, 0), new OrderLine(product, 4));

		product.update("Renamed coffee", 2000, null, null);

		saveOrder(DAY.atTime(11, 0), new OrderLine(product, 2));

		product.delete();

		assertThat(product.isDeleted()).isTrue();

		assertThat(findTopProducts(DAY, DAY))
			.extracting(TopProductProjection::getProductId, TopProductProjection::getProductName,
				TopProductProjection::getTotalQuantity)
			.containsExactly(tuple(product.getId(), "Renamed coffee", 6L));
	}

	@Test
	@DisplayName("이름이 같은 서로 다른 상품은 상품 ID별로 구분하고 판매 이력이 없는 상품은 제외한다")
	void findTopProductsGroupedByProductId() {
		Product first = saveProduct("Coffee", 1000);
		Product second = saveProduct("Coffee", 2000);
		saveProduct("Unsold coffee", 1000);

		saveOrder(DAY.atTime(10, 0), new OrderLine(first, 2), new OrderLine(second, 5));

		assertThat(findTopProducts(DAY, DAY))
			.extracting(TopProductProjection::getProductId, TopProductProjection::getProductName,
				TopProductProjection::getTotalQuantity)
			.containsExactly(
				tuple(second.getId(), "Coffee", 5L),
				tuple(first.getId(), "Coffee", 2L));
	}

	@Test
	@DisplayName("누적 판매 수량이 Integer 최대값을 넘어도 Long 타입으로 정확하게 반환한다")
	void findTopProductsWithLargeQuantity() {
		Product product = saveProduct("Coffee", 1);

		// 개별 주문 금액은 int 범위 이내이고 누적 판매 수량만 int 범위를 초과한다.
		saveOrder(DAY.atTime(10, 0), new OrderLine(product, 1_500_000_000));
		saveOrder(DAY.atTime(11, 0), new OrderLine(product, 1_500_000_000));

		List<TopProductProjection> result = findTopProducts(DAY, DAY);

		assertThat(result).hasSize(1);
		assertThat(result.get(0).getTotalQuantity()).isEqualTo(3_000_000_000L);
	}

	@Test
	@DisplayName("조회 기간 내 판매 이력이 없으면 빈 목록을 반환한다")
	void findTopProductsWithoutOrders() {
		Product product = saveProduct("Coffee", 1000);

		saveOrder(DAY.minusDays(1).atTime(10, 0), new OrderLine(product, 3));

		assertThat(findTopProducts(DAY, DAY)).isEmpty();
	}

	@Test
	@DisplayName("조회 기간 내 취소 주문만 존재하면 빈 목록을 반환한다")
	void findTopProductsWithOnlyCanceledOrders() {
		Product product = saveProduct("Coffee", 1000);

		Order canceled = saveOrder(DAY.atTime(10, 0), new OrderLine(product, 3));
		cancelOrderForTest(canceled);

		assertThat(findTopProducts(DAY, DAY)).isEmpty();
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

		// 주문 취소 도메인 메서드가 없어 테스트 DB에서만 취소 주문을 준비한다.
		int updatedRows = entityManager.getEntityManager()
			.createQuery("UPDATE Order o SET o.status = :status WHERE o.id = :id")
			.setParameter("status", OrderStatus.CANCELED)
			.setParameter("id", order.getId())
			.executeUpdate();

		assertThat(updatedRows).isEqualTo(1);

		entityManager.clear();
	}

	private List<TopProductProjection> findTopProducts(LocalDate startDate, LocalDate endDate) {
		entityManager.flush();
		entityManager.clear();

		return adminTopProductRepository.findTopProducts(
			startDate.atStartOfDay(),
			endDate.plusDays(1).atStartOfDay(),
			PageRequest.of(0, 3));
	}

	@TestConfiguration(proxyBeanMethods = false)
	@EnableJpaAuditing(dateTimeProviderRef = "topProductTestDateTimeProvider")
	static class AuditingConfig {

		@Bean
		TestDateTimeProvider topProductTestDateTimeProvider() {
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
