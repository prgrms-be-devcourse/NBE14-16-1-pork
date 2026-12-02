package com.gridsandcircles.notification.listener;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.gridsandcircles.global.config.JpaAuditingConfig;
import com.gridsandcircles.notification.dto.OrderCanceledNotificationResponse;
import com.gridsandcircles.notification.dto.OrderCreatedNotificationResponse;
import com.gridsandcircles.notification.dto.OrderUpdatedNotificationResponse;
import com.gridsandcircles.notification.dto.ShipmentsMergedNotificationResponse;
import com.gridsandcircles.notification.sse.SseEmitterRegistry;
import com.gridsandcircles.order.dto.OrderCreateRequest;
import com.gridsandcircles.order.dto.OrderCreateRequest.Item;
import com.gridsandcircles.order.dto.OrderCreateResponse;
import com.gridsandcircles.order.dto.OrderUpdateRequest;
import com.gridsandcircles.order.service.OrderService;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;
import com.gridsandcircles.shipment.event.ShipmentsMergedEvent;

/**
 * 커밋 이후에만 알림이 나가는지 확인하려면 실제로 커밋해야 하므로 테스트 트랜잭션을 쓰지 않는다.
 * 테스트에서는 비동기 설정(AsyncConfig)을 불러오지 않아 리스너가 바로 실행된다.
 */
@DataJpaTest(properties = {
	"spring.datasource.url=jdbc:h2:mem:sse_notification_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
	"spring.test.database.replace=NONE",
	"spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@Import({JpaAuditingConfig.class, OrderService.class, SseNotificationListener.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class SseNotificationListenerTest {

	private static final String EMAIL = "customer@example.com";
	private static final String ADDRESS = "서울시 강남구 테헤란로 1";
	private static final String POSTCODE = "06236";

	@MockitoBean
	private SseEmitterRegistry sseEmitterRegistry;

	@Autowired
	private OrderService orderService;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PlatformTransactionManager transactionManager;

	private TransactionTemplate transactions;
	private Integer productId;

	@BeforeEach
	void setUp() {
		transactions = new TransactionTemplate(transactionManager);
		productId = productRepository.save(Product.builder().name("Columbia Nariño").price(5000).build()).getId();
	}

	@AfterEach
	void cleanUp() {
		transactions.executeWithoutResult(status -> {
			jdbcTemplate.update("DELETE FROM order_items");
			jdbcTemplate.update("DELETE FROM orders");
			jdbcTemplate.update("DELETE FROM products");
		});
	}

	private OrderCreateResponse createOrder() {
		return orderService.create(new OrderCreateRequest(EMAIL, ADDRESS, POSTCODE, List.of(new Item(productId, 2))));
	}

	@Test
	@DisplayName("주문이 저장(커밋)되면 관리자에게 새 주문 알림을 보낸다")
	void notifyOrderCreated() {
		OrderCreateResponse response = createOrder();

		verify(sseEmitterRegistry).broadcast(SseNotificationListener.ORDER_CREATED_EVENT,
			new OrderCreatedNotificationResponse(response.orderId(), EMAIL, 10000, response.createdAt()));
	}

	@Test
	@DisplayName("주문 수정이 저장(커밋)되면 수정 전후 금액과 함께 알림을 보낸다")
	void notifyOrderUpdated() {
		OrderCreateResponse response = createOrder();

		orderService.update(response.orderId(),
			new OrderUpdateRequest(ADDRESS, POSTCODE, List.of(new Item(productId, 3))));

		verify(sseEmitterRegistry).broadcast(SseNotificationListener.ORDER_UPDATED_EVENT,
			new OrderUpdatedNotificationResponse(response.orderId(), EMAIL, 10000, 15000));
	}

	@Test
	@DisplayName("주문 취소가 저장(커밋)되면 취소 알림을 보낸다")
	void notifyOrderCanceled() {
		OrderCreateResponse response = createOrder();

		orderService.cancel(response.orderId());

		verify(sseEmitterRegistry).broadcast(SseNotificationListener.ORDER_CANCELED_EVENT,
			new OrderCanceledNotificationResponse(response.orderId(), EMAIL, 10000));
	}

	@Test
	@DisplayName("주문이 롤백되면 알림을 보내지 않는다")
	void doNotNotifyWhenRolledBack() {
		transactions.executeWithoutResult(status -> {
			createOrder();
			status.setRollbackOnly();
		});

		verify(sseEmitterRegistry, never()).broadcast(any(), any());
	}

	@Test
	@DisplayName("배송 집계 이벤트를 받으면 집계 결과를 알림으로 보낸다")
	void notifyShipmentsMerged() {
		SseEmitterRegistry registry = mock(SseEmitterRegistry.class);
		SseNotificationListener listener = new SseNotificationListener(registry);
		LocalDate cutoffDate = LocalDate.of(2026, 12, 2);

		listener.notifyShipmentsMerged(new ShipmentsMergedEvent(cutoffDate, 3, 2, 30000L));

		verify(registry).broadcast(SseNotificationListener.SHIPMENTS_MERGED_EVENT,
			new ShipmentsMergedNotificationResponse(cutoffDate, 3, 2, 30000L));
	}
}
