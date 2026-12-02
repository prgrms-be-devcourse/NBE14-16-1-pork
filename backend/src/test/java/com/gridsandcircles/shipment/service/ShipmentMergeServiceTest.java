package com.gridsandcircles.shipment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderLine;
import com.gridsandcircles.order.repository.OrderRepository;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;
import com.gridsandcircles.shipment.entity.Shipment;
import com.gridsandcircles.shipment.event.ShipmentsMergedEvent;
import com.gridsandcircles.shipment.repository.ShipmentRepository;

@DataJpaTest(properties = {
	"spring.datasource.url=jdbc:h2:mem:shipment_merge_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
	"spring.test.database.replace=NONE",
	"spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@Import({
	ShipmentMergeService.class,
	ShipmentMergeServiceTest.AuditConfig.class
})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@RecordApplicationEvents
class ShipmentMergeServiceTest {

	private static final LocalDate CUTOFF_DATE = LocalDate.of(2026, 11, 30);
	private static final LocalDateTime CUTOFF_TIME = CUTOFF_DATE.atTime(14, 0);
	private static final String EMAIL = "customer@example.com";
	private static final String ADDRESS = "서울특별시 강남구";
	private static final String POSTCODE = "06133";

	@Autowired
	private ShipmentMergeService shipmentMergeService;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private ShipmentRepository shipmentRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Autowired
	private FixedDateTimeProvider auditClock;

	@Autowired
	private ApplicationEvents applicationEvents;

	private TransactionTemplate transactions;
	private Integer productId;

	@BeforeEach
	void setUp() {
		transactions = new TransactionTemplate(transactionManager);
		auditClock.setNow(CUTOFF_TIME.minusSeconds(1));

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
	@DisplayName("동일 고객과 배송지의 주문을 마감시간에 하나의 배송으로 병합한다")
	void mergeSameGroupAtCutoff() {
		Integer firstId = saveOrder(
			EMAIL, ADDRESS, POSTCODE, CUTOFF_TIME.minusDays(1));
		Integer secondId = saveOrder(
			EMAIL, ADDRESS, POSTCODE, CUTOFF_TIME.minusSeconds(1));

		assertThat(mergeAt(CUTOFF_TIME)).isEqualTo(2);
		assertThat(shipmentRepository.count()).isEqualTo(1);
		assertThat(orderRepository.count()).isEqualTo(2);

		Integer shipmentId = assertConfirmed(firstId);
		assertThat(assertConfirmed(secondId)).isEqualTo(shipmentId);

		assertThat(jdbcTemplate.queryForObject(
			"SELECT total_price FROM orders WHERE order_id = ?",
			Integer.class, firstId)).isEqualTo(10000);

		assertThat(jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM order_items",
			Integer.class)).isEqualTo(2);
	}

	@Test
	@DisplayName("이메일, 주소 또는 우편번호가 다르면 별도 배송으로 분리한다")
	void separateDifferentGroups() {
		LocalDateTime orderedAt = CUTOFF_TIME.minusMinutes(1);

		Integer firstId = saveOrder(EMAIL, ADDRESS, POSTCODE, orderedAt);
		Integer secondId = saveOrder(
			"another@example.com", ADDRESS, POSTCODE, orderedAt);
		Integer thirdId = saveOrder(
			EMAIL, "서울특별시 서초구", POSTCODE, orderedAt);
		Integer fourthId = saveOrder(
			EMAIL, ADDRESS, "06134", orderedAt);

		assertThat(mergeAt(CUTOFF_TIME)).isEqualTo(4);
		assertThat(shipmentRepository.count()).isEqualTo(4);

		assertThat(List.of(
			assertConfirmed(firstId),
			assertConfirmed(secondId),
			assertConfirmed(thirdId),
			assertConfirmed(fourthId)))
			.doesNotHaveDuplicates();
	}

	@Test
	@DisplayName("취소 주문과 다른 마감일에 해당하는 주문은 집계에서 제외한다")
	void excludeIneligibleOrders() {
		Integer eligibleId = saveOrder(
			EMAIL, ADDRESS, POSTCODE, CUTOFF_TIME.minusSeconds(1));
		Integer canceledId = saveOrder(
			EMAIL, ADDRESS, POSTCODE, CUTOFF_TIME.minusMinutes(10));
		Integer futureId = saveOrder(
			EMAIL, ADDRESS, POSTCODE, CUTOFF_TIME);
		Integer pastId = saveOrder(
			EMAIL, ADDRESS, POSTCODE, CUTOFF_TIME.minusDays(1).minusSeconds(1));

		assertThat(jdbcTemplate.update(
			"UPDATE orders SET status = ? WHERE order_id = ?",
			"CANCELED", canceledId)).isEqualTo(1);

		assertThat(mergeAt(CUTOFF_TIME)).isEqualTo(1);
		assertThat(shipmentRepository.count()).isEqualTo(1);

		assertConfirmed(eligibleId);
		assertThat(readStatus(canceledId)).isEqualTo("CANCELED");
		assertThat(readShipmentId(canceledId)).isNull();
		assertPending(futureId);
		assertPending(pastId);
	}

	@Test
	@DisplayName("마감시간 이전에 배송 집계를 실행하면 거부한다")
	void rejectBeforeCutoff() {
		Integer orderId = saveOrder(
			EMAIL, ADDRESS, POSTCODE, CUTOFF_TIME.minusMinutes(10));

		assertThatThrownBy(() -> mergeAt(CUTOFF_TIME.minusSeconds(1)))
			.isInstanceOfSatisfying(BusinessException.class, exception ->
				assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));

		assertThat(shipmentRepository.count()).isZero();
		assertPending(orderId);
	}

	@Test
	@DisplayName("동일 집계를 반복해도 배송이 중복 생성되지 않는다")
	void preventDuplicateMerge() {
		Integer firstId = saveOrder(
			EMAIL, ADDRESS, POSTCODE, CUTOFF_TIME.minusMinutes(1));
		Integer secondId = saveOrder(
			EMAIL, ADDRESS, POSTCODE, CUTOFF_TIME.minusSeconds(1));

		assertThat(mergeAt(CUTOFF_TIME)).isEqualTo(2);
		Integer shipmentId = assertConfirmed(firstId);

		assertThat(mergeAt(CUTOFF_TIME.plusMinutes(1))).isZero();
		assertThat(mergeAt(CUTOFF_TIME.plusMinutes(2))).isZero();

		assertThat(shipmentRepository.count()).isEqualTo(1);
		assertThat(assertConfirmed(firstId)).isEqualTo(shipmentId);
		assertThat(assertConfirmed(secondId)).isEqualTo(shipmentId);
	}

	@Test
	@DisplayName("동일한 배송 그룹이 존재하면 기존 배송을 재사용한다")
	void reuseExistingShipment() {
		Shipment existing = shipmentRepository.saveAndFlush(
			Shipment.builder()
				.email(EMAIL)
				.address(ADDRESS)
				.postcode(POSTCODE)
				.cutoffDate(CUTOFF_DATE)
				.build());

		Integer orderId = saveOrder(
			EMAIL, ADDRESS, POSTCODE, CUTOFF_TIME.minusMinutes(1));

		assertThat(mergeAt(CUTOFF_TIME)).isEqualTo(1);
		assertThat(shipmentRepository.count()).isEqualTo(1);
		assertThat(assertConfirmed(orderId)).isEqualTo(existing.getId());
	}

	@Test
	@DisplayName("집계 대상이 없으면 배송을 생성하지 않고 0을 반환한다")
	void mergeEmptyOrders() {
		assertThat(mergeAt(CUTOFF_TIME)).isZero();
		assertThat(shipmentRepository.count()).isZero();
	}

	@Test
	@DisplayName("두 번째 배송 그룹 처리 중 오류가 발생하면 첫 번째 변경도 롤백한다")
	void rollbackAllChangesOnFailure() {
		Integer firstId = saveOrder(
			EMAIL, ADDRESS, POSTCODE, CUTOFF_TIME.minusMinutes(1));
		Integer brokenId = saveOrder(
			"broken@example.com", ADDRESS, POSTCODE, CUTOFF_TIME.minusMinutes(1));

		assertThat(firstId).isLessThan(brokenId);

		// 이전 데이터에 잘못된 주소가 남아 있는 상황을 테스트 DB에서 재현한다.
		assertThat(jdbcTemplate.update(
			"UPDATE orders SET address = ? WHERE order_id = ?",
			" ", brokenId)).isEqualTo(1);

		assertThatThrownBy(() -> mergeAt(CUTOFF_TIME))
			.isInstanceOfSatisfying(BusinessException.class, exception -> {
				assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_REQUEST);
				assertThat(exception.getMessage()).contains("배송 주소");
			});

		// 서비스 트랜잭션 종료 후 실제 DB를 다시 조회한다.
		assertThat(shipmentRepository.count()).isZero();
		assertThat(orderRepository.count()).isEqualTo(2);
		assertPending(firstId);
		assertPending(brokenId);
	}

	@Test
	@DisplayName("집계 마감일 또는 현재 시각이 누락되면 거부한다")
	void rejectMissingArguments() {
		assertThatThrownBy(() -> shipmentMergeService.merge(null, CUTOFF_TIME))
			.isInstanceOfSatisfying(BusinessException.class, exception ->
				assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));

		assertThatThrownBy(() -> shipmentMergeService.merge(CUTOFF_DATE, null))
			.isInstanceOfSatisfying(BusinessException.class, exception ->
				assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));

		assertThat(shipmentRepository.count()).isZero();
	}

	@Test
	@DisplayName("집계가 끝나면 주문 수·배송 수·총 주문 금액을 담은 이벤트를 발행한다")
	void publishMergedEvent() {
		saveOrder(EMAIL, ADDRESS, POSTCODE, CUTOFF_TIME.minusHours(2));
		saveOrder(EMAIL, ADDRESS, POSTCODE, CUTOFF_TIME.minusHours(1));
		saveOrder("other@example.com", ADDRESS, POSTCODE, CUTOFF_TIME.minusHours(1));

		mergeAt(CUTOFF_TIME);

		assertThat(applicationEvents.stream(ShipmentsMergedEvent.class))
			.containsExactly(new ShipmentsMergedEvent(CUTOFF_DATE, 3, 2, 30000));
	}

	@Test
	@DisplayName("집계할 주문이 없으면 이벤트를 발행하지 않는다")
	void doNotPublishWhenNothingMerged() {
		mergeAt(CUTOFF_TIME);

		assertThat(applicationEvents.stream(ShipmentsMergedEvent.class)).isEmpty();
	}

	private Integer saveOrder(
		String email, String address, String postcode, LocalDateTime orderedAt) {
		auditClock.setNow(orderedAt);

		return transactions.execute(status -> {
			Product product = productRepository.findById(productId).orElseThrow();
			Order order = Order.create(
				email, address, postcode, List.of(new OrderLine(product, 2)));

			return orderRepository.saveAndFlush(order).getId();
		});
	}

	private int mergeAt(LocalDateTime now) {
		auditClock.setNow(now);
		return shipmentMergeService.merge(CUTOFF_DATE, now);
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
	@EnableJpaAuditing(dateTimeProviderRef = "shipmentMergeDateTimeProvider")
	static class AuditConfig {

		@Bean
		FixedDateTimeProvider shipmentMergeDateTimeProvider() {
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
