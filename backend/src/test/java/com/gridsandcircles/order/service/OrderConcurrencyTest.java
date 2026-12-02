package com.gridsandcircles.order.service;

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
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.gridsandcircles.order.dto.OrderCreateRequest;
import com.gridsandcircles.order.dto.OrderUpdateRequest;
import com.gridsandcircles.order.repository.OrderRepository;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;
import com.gridsandcircles.shipment.repository.ShipmentRepository;
import com.gridsandcircles.shipment.service.ShipmentMergeService;

@DataJpaTest(properties = {
	"spring.datasource.url=jdbc:h2:mem:order_concurrency_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
	"spring.test.database.replace=NONE",
	"spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@Import({OrderService.class, ShipmentMergeService.class, OrderConcurrencyTest.AuditConfig.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class OrderConcurrencyTest {

	private static final LocalDateTime CUTOFF_TIME = LocalDate.of(2026, 11, 30).atTime(14, 0);
	private static final LocalDateTime BEFORE_CUTOFF = CUTOFF_TIME.minusSeconds(1);
	private static final String ADDRESS = "서울특별시 강남구";
	private static final String POSTCODE = "06133";

	@Autowired
	private OrderService orderService;

	@Autowired
	private ShipmentMergeService shipmentMergeService;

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
	private TransactionTemplate newTransactions;
	private Integer productId;
	private Integer otherProductId;
	private Integer orderId;

	@BeforeEach
	void setUp() {
		transactions = new TransactionTemplate(transactionManager);
		newTransactions = new TransactionTemplate(transactionManager);
		newTransactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

		auditClock.setNow(CUTOFF_TIME.minusMinutes(1));
		productId = productRepository.saveAndFlush(Product.builder().name("테스트 원두").price(5000).build()).getId();
		otherProductId = productRepository.saveAndFlush(Product.builder().name("다른 원두").price(5000).build()).getId();
		orderId = orderService.create(new OrderCreateRequest(
			"customer@example.com", ADDRESS, POSTCODE,
			List.of(new OrderCreateRequest.Item(productId, 2), new OrderCreateRequest.Item(otherProductId, 1))))
			.orderId();
		auditClock.setNow(CUTOFF_TIME);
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
	@DisplayName("마감 직전 취소가 집계보다 늦게 저장되면 취소가 실패하고 집계 결과가 남는다")
	void cancelLosesToConcurrentMerge() {
		assertThatThrownBy(() -> transactions.executeWithoutResult(status -> {
			orderRepository.findById(orderId).orElseThrow();
			newTransactions.executeWithoutResult(inner -> merge());
			orderService.cancel(orderId, BEFORE_CUTOFF);
		})).isInstanceOf(OptimisticLockingFailureException.class);

		assertThat(readStatus()).isEqualTo("CONFIRMED");
		assertThat(shipmentRepository.count()).isEqualTo(1);
	}

	@Test
	@DisplayName("마감 직전 수정이 집계보다 늦게 저장되면 수정이 실패하고 주문은 그대로 남는다")
	void updateLosesToConcurrentMerge() {
		OrderUpdateRequest request = new OrderUpdateRequest(
			ADDRESS, POSTCODE, List.of(new OrderCreateRequest.Item(productId, 1)));

		assertThatThrownBy(() -> transactions.executeWithoutResult(status -> {
			orderRepository.findById(orderId).orElseThrow();
			newTransactions.executeWithoutResult(inner -> merge());
			orderService.update(orderId, request, BEFORE_CUTOFF);
		})).isInstanceOf(OptimisticLockingFailureException.class);

		assertThat(readStatus()).isEqualTo("CONFIRMED");
		assertThat(jdbcTemplate.queryForObject(
			"SELECT quantity FROM order_items WHERE order_id = ? AND product_id = ?", Integer.class, orderId, productId))
			.isEqualTo(2);
	}

	@Test
	@DisplayName("집계 중에 취소가 먼저 저장되면 그 날짜 집계는 실패하고, 다시 집계해도 취소 주문은 빠진다")
	void mergeLosesToConcurrentCancel() {
		assertThatThrownBy(() -> transactions.executeWithoutResult(status -> {
			merge();
			newTransactions.executeWithoutResult(inner -> orderService.cancel(orderId, BEFORE_CUTOFF));
		})).isInstanceOf(OptimisticLockingFailureException.class);

		assertThat(readStatus()).isEqualTo("CANCELED");
		assertThat(shipmentRepository.count()).isZero();

		transactions.executeWithoutResult(status -> merge());

		assertThat(readStatus()).isEqualTo("CANCELED");
		assertThat(shipmentRepository.count()).isZero();
	}

	@Test
	@DisplayName("같은 주문을 두 요청이 동시에 수정하면 나중에 저장하는 수정이 실패하고 총액과 상품이 어긋나지 않는다")
	void concurrentUpdatesKeepTotalConsistent() {
		assertThatThrownBy(() -> transactions.executeWithoutResult(status -> {
			orderRepository.findById(orderId).orElseThrow();
			newTransactions.executeWithoutResult(inner -> orderService.update(orderId, request(1, 1), BEFORE_CUTOFF));
			orderService.update(orderId, request(2, 3), BEFORE_CUTOFF);
		})).isInstanceOf(OptimisticLockingFailureException.class);

		assertThat(jdbcTemplate.queryForObject(
			"SELECT total_price FROM orders WHERE order_id = ?", Integer.class, orderId)).isEqualTo(10000);
		assertThat(jdbcTemplate.queryForObject(
			"SELECT SUM(quantity * unit_price) FROM order_items WHERE order_id = ?", Integer.class, orderId))
			.isEqualTo(10000);
	}

	@Test
	@DisplayName("총액과 배송지가 그대로이고 상품 수량만 바뀌어도 주문 수정 시각을 갱신한다")
	void updateRefreshesUpdatedAtWhenOnlyItemsChange() {
		LocalDateTime editedAt = CUTOFF_TIME.minusSeconds(30);
		auditClock.setNow(editedAt);

		orderService.update(orderId, request(1, 2), BEFORE_CUTOFF);

		assertThat(jdbcTemplate.queryForObject(
			"SELECT total_price FROM orders WHERE order_id = ?", Integer.class, orderId)).isEqualTo(15000);
		assertThat(jdbcTemplate.queryForObject(
			"SELECT updated_at FROM orders WHERE order_id = ?", LocalDateTime.class, orderId)).isEqualTo(editedAt);
	}

	private OrderUpdateRequest request(int quantity, int otherQuantity) {
		return new OrderUpdateRequest(ADDRESS, POSTCODE, List.of(
			new OrderCreateRequest.Item(productId, quantity),
			new OrderCreateRequest.Item(otherProductId, otherQuantity)));
	}

	private void merge() {
		shipmentMergeService.merge(CUTOFF_TIME.toLocalDate(), CUTOFF_TIME);
	}

	private String readStatus() {
		return jdbcTemplate.queryForObject("SELECT status FROM orders WHERE order_id = ?", String.class, orderId);
	}

	@TestConfiguration(proxyBeanMethods = false)
	@EnableJpaAuditing(dateTimeProviderRef = "orderConcurrencyDateTimeProvider")
	static class AuditConfig {

		@Bean
		FixedDateTimeProvider orderConcurrencyDateTimeProvider() {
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
