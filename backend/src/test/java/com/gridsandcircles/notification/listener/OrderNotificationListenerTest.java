package com.gridsandcircles.notification.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
import com.gridsandcircles.notification.dto.OrderNotificationResponse;
import com.gridsandcircles.notification.sse.SseEmitterRegistry;
import com.gridsandcircles.order.dto.OrderCreateRequest;
import com.gridsandcircles.order.dto.OrderCreateRequest.Item;
import com.gridsandcircles.order.dto.OrderCreateResponse;
import com.gridsandcircles.order.service.OrderService;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;

/**
 * 커밋 이후에만 알림이 나가는지 확인하려면 실제로 커밋해야 하므로 테스트 트랜잭션을 쓰지 않는다.
 */
@DataJpaTest(properties = {
	"spring.datasource.url=jdbc:h2:mem:order_notification_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
	"spring.test.database.replace=NONE",
	"spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@Import({JpaAuditingConfig.class, OrderService.class, OrderNotificationListener.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class OrderNotificationListenerTest {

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

	private OrderCreateRequest request() {
		return new OrderCreateRequest("customer@example.com", "서울시 강남구 테헤란로 1", "06236",
			List.of(new Item(productId, 2)));
	}

	@Test
	@DisplayName("주문이 저장(커밋)되면 관리자에게 새 주문 알림을 보낸다")
	void notifyAfterCommit() {
		OrderCreateResponse response = orderService.create(request());

		ArgumentCaptor<OrderNotificationResponse> captor = ArgumentCaptor.forClass(OrderNotificationResponse.class);
		verify(sseEmitterRegistry).broadcast(eq(OrderNotificationListener.ORDER_CREATED_EVENT), captor.capture());
		OrderNotificationResponse notification = captor.getValue();
		assertThat(notification.orderId()).isEqualTo(response.orderId());
		assertThat(notification.email()).isEqualTo("customer@example.com");
		assertThat(notification.totalPrice()).isEqualTo(10000);
		assertThat(notification.createdAt()).isEqualTo(response.createdAt());
	}

	@Test
	@DisplayName("주문이 롤백되면 알림을 보내지 않는다")
	void doNotNotifyWhenRolledBack() {
		transactions.executeWithoutResult(status -> {
			orderService.create(request());
			status.setRollbackOnly();
		});

		verify(sseEmitterRegistry, never()).broadcast(any(), any());
	}
}
