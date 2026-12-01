package com.gridsandcircles.shipment.scheduler;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAccessor;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderLine;
import com.gridsandcircles.order.repository.OrderRepository;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;
import com.gridsandcircles.shipment.repository.ShipmentRepository;
import com.gridsandcircles.shipment.service.ShipmentMergeService;

@DataJpaTest(properties = {
	"spring.datasource.url=jdbc:h2:mem:shipment_scheduler_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
	"spring.test.database.replace=NONE",
	"spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@Import({
	ShipmentScheduler.class,
	ShipmentMergeService.class,
	ShipmentSchedulerIntegrationTest.AuditConfig.class
})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class ShipmentSchedulerIntegrationTest {

	private static final LocalDateTime CUTOFF_TIME =
		LocalDate.of(2026, 11, 30).atTime(14, 0);

	private static final String EMAIL = "customer@example.com";
	private static final String ADDRESS = "서울특별시 강남구";
	private static final String POSTCODE = "06133";

	@Autowired
	private ShipmentScheduler shipmentScheduler;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private ShipmentRepository shipmentRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Autowired
	private FixedDateTimeProvider auditClock;

	private TransactionTemplate transactions;
	private Integer productId;

	@BeforeEach
	void setUp() {
		transactions = new TransactionTemplate(transactionManager);
		auditClock.setNow(CUTOFF_TIME.minusMinutes(10));

		productId = productRepository.saveAndFlush(
			Product.builder()
				.name("테스트 원두")
				.price(5000)
				.build())
			.getId();
	}

	@AfterEach
	void cleanUp() {
		transactions.executeWithoutResult(status -> {
			jdbcTemplate.update("DELETE FROM order_items");
			jdbcTemplate.update("DELETE FROM orders");
			jdbcTemplate.update("DELETE FROM shipments");
			jdbcTemplate.update("DELETE FROM products");
		});
	}

	@Test
	@DisplayName("14시 경계를 지키고 첫 집계 이후 저장된 누락 주문은 기존 배송에 연결한다")
	void recoverLateOrderWithoutDuplicateShipment() {
		Integer firstId = saveOrder(CUTOFF_TIME.minusMinutes(1));

		runAt(CUTOFF_TIME.minusSeconds(1));

		assertPending(firstId);
		assertThat(shipmentRepository.count()).isZero();

		runAt(CUTOFF_TIME);

		Integer shipmentId = assertConfirmed(firstId);
		assertThat(shipmentRepository.count()).isEqualTo(1);

		// 첫 집계 이후에 저장된 마감 직전 주문을 재현한다.
		Integer lateId = saveOrder(CUTOFF_TIME.minusSeconds(1));
		Integer futureId = saveOrder(CUTOFF_TIME);

		assertPending(lateId);
		assertPending(futureId);

		runAt(CUTOFF_TIME.plusMinutes(1));

		assertThat(assertConfirmed(firstId)).isEqualTo(shipmentId);
		assertThat(assertConfirmed(lateId)).isEqualTo(shipmentId);
		assertPending(futureId);
		assertThat(shipmentRepository.count()).isEqualTo(1);
	}

	@Test
	@DisplayName("한 날짜의 집계 실패는 다른 날짜에 영향을 주지 않고 다음 실행에서 복구한다")
	void isolateDateFailureAndRetry() {
		LocalDateTime yesterday = CUTOFF_TIME.minusDays(1).minusMinutes(1);

		Integer firstId = saveOrder(yesterday);
		Integer brokenId = saveOrder(yesterday);
		Integer todayId = saveOrder(CUTOFF_TIME.minusMinutes(1));
		Integer futureId = saveOrder(CUTOFF_TIME);

		assertThat(firstId).isLessThan(brokenId);

		// 테스트 DB에서 이전 주문에 잘못된 주소가 남은 상황을 재현한다.
		assertThat(jdbcTemplate.update(
			"UPDATE orders SET address = ? WHERE order_id = ?",
			" ", brokenId)).isEqualTo(1);

		runAt(CUTOFF_TIME);

		// 실패한 날짜의 모든 변경은 롤백된다.
		assertPending(firstId);
		assertPending(brokenId);

		// 다른 날짜의 집계는 정상적으로 커밋된다.
		Integer todayShipmentId = assertConfirmed(todayId);
		assertPending(futureId);
		assertThat(shipmentRepository.count()).isEqualTo(1);

		// 오류 원인이 해결된 뒤 다음 스케줄러 실행을 재현한다.
		assertThat(jdbcTemplate.update(
			"UPDATE orders SET address = ? WHERE order_id = ?",
			ADDRESS, brokenId)).isEqualTo(1);

		runAt(CUTOFF_TIME.plusMinutes(1));

		Integer recoveredShipmentId = assertConfirmed(firstId);

		assertThat(assertConfirmed(brokenId)).isEqualTo(recoveredShipmentId);
		assertThat(recoveredShipmentId).isNotEqualTo(todayShipmentId);
		assertThat(assertConfirmed(todayId)).isEqualTo(todayShipmentId);
		assertPending(futureId);
		assertThat(shipmentRepository.count()).isEqualTo(2);

		// 다시 실행해도 배송이 추가로 생성되지 않는다.
		runAt(CUTOFF_TIME.plusMinutes(2));

		assertThat(shipmentRepository.count()).isEqualTo(2);
		assertThat(assertConfirmed(todayId)).isEqualTo(todayShipmentId);
	}

	private Integer saveOrder(LocalDateTime orderedAt) {
		auditClock.setNow(orderedAt);

		return transactions.execute(status -> {
			Product product = productRepository.findById(productId).orElseThrow();
			Order order = Order.create(
				EMAIL, ADDRESS, POSTCODE, List.of(new OrderLine(product, 2)));

			return orderRepository.saveAndFlush(order).getId();
		});
	}

	private void runAt(LocalDateTime now) {
		auditClock.setNow(now);
		shipmentScheduler.mergeDueOrders(now);
	}

	private String readStatus(Integer orderId) {
		return jdbcTemplate.queryForObject(
			"SELECT status FROM orders WHERE order_id = ?",
			String.class, orderId);
	}

	private Integer readShipmentId(Integer orderId) {
		return jdbcTemplate.queryForObject(
			"SELECT shipment_id FROM orders WHERE order_id = ?",
			Integer.class, orderId);
	}

	private void assertPending(Integer orderId) {
		assertThat(readStatus(orderId)).isEqualTo("PENDING");
		assertThat(readShipmentId(orderId)).isNull();
	}

	private Integer assertConfirmed(Integer orderId) {
		assertThat(readStatus(orderId)).isEqualTo("CONFIRMED");

		Integer shipmentId = readShipmentId(orderId);

		assertThat(shipmentId).isNotNull();
		return shipmentId;
	}

	@TestConfiguration(proxyBeanMethods = false)
	@EnableJpaAuditing(dateTimeProviderRef = "shipmentSchedulerDateTimeProvider")
	static class AuditConfig {

		@Bean
		FixedDateTimeProvider shipmentSchedulerDateTimeProvider() {
			return new FixedDateTimeProvider();
		}
	}

	static class FixedDateTimeProvider implements DateTimeProvider {

		private LocalDateTime now = CUTOFF_TIME;

		void setNow(LocalDateTime now) {
			this.now = now;
		}

		@Override
		public Optional<TemporalAccessor> getNow() {
			return Optional.of(now);
		}
	}
}
