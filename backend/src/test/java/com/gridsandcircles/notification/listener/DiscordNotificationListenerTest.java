package com.gridsandcircles.notification.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
import org.springframework.web.client.ResourceAccessException;

import com.gridsandcircles.global.config.JpaAuditingConfig;
import com.gridsandcircles.notification.discord.DiscordMessage;
import com.gridsandcircles.notification.discord.DiscordWebhookClient;
import com.gridsandcircles.order.dto.OrderCreateRequest;
import com.gridsandcircles.order.dto.OrderCreateRequest.Item;
import com.gridsandcircles.order.dto.OrderCreateResponse;
import com.gridsandcircles.order.event.OrderCanceledEvent;
import com.gridsandcircles.order.event.OrderCreatedEvent;
import com.gridsandcircles.order.event.OrderUpdatedEvent;
import com.gridsandcircles.order.repository.OrderRepository;
import com.gridsandcircles.order.service.OrderService;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;
import com.gridsandcircles.shipment.event.ShipmentsMergedEvent;

@DataJpaTest(properties = {
	"spring.datasource.url=jdbc:h2:mem:discord_notification_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
	"spring.test.database.replace=NONE",
	"spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@Import({JpaAuditingConfig.class, OrderService.class, DiscordNotificationListener.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class DiscordNotificationListenerTest {

	@MockitoBean
	private DiscordWebhookClient discordWebhookClient;

	@Autowired
	private OrderService orderService;

	@Autowired
	private OrderRepository orderRepository;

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
		given(discordWebhookClient.isEnabled()).willReturn(true);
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
	@DisplayName("주문이 저장(커밋)되면 Discord로 새 주문 알림을 보낸다")
	void notifyAfterCommit() {
		OrderCreateResponse response = orderService.create(request());

		verify(discordWebhookClient).send(DiscordNotificationListener.message(
			new OrderCreatedEvent(response.orderId(), "customer@example.com", 10000, response.createdAt())));
	}

	@Test
	@DisplayName("주문 취소가 저장(커밋)되면 Discord로 취소 알림을 보낸다")
	void notifyCancelAfterCommit() {
		OrderCreateResponse response = orderService.create(request());

		orderService.cancel(response.orderId());

		verify(discordWebhookClient).send(DiscordNotificationListener.message(
			new OrderCanceledEvent(response.orderId(), "customer@example.com", 10000)));
	}

	@Test
	@DisplayName("주문이 롤백되면 Discord 알림을 보내지 않는다")
	void doNotNotifyWhenRolledBack() {
		transactions.executeWithoutResult(status -> {
			orderService.create(request());
			status.setRollbackOnly();
		});

		verify(discordWebhookClient, never()).send(any());
	}

	@Test
	@DisplayName("웹훅 주소가 없으면 Discord 알림을 보내지 않는다")
	void doNotNotifyWhenDisabled() {
		given(discordWebhookClient.isEnabled()).willReturn(false);

		orderService.create(request());

		verify(discordWebhookClient, never()).send(any());
	}

	@Test
	@DisplayName("Discord 전송이 실패해도 주문은 저장된다")
	void orderSucceedsWhenDiscordFails() {
		willThrow(new ResourceAccessException("timeout")).given(discordWebhookClient).send(any());

		OrderCreateResponse response = orderService.create(request());

		assertThat(orderRepository.findById(response.orderId())).isPresent();
	}

	@Test
	@DisplayName("알림 종류별로 제목·색을 나누고, 이메일 일부를 가린 내용을 만든다")
	void messages() {
		assertThat(DiscordNotificationListener.message(new OrderCreatedEvent(7, "customer@example.com", 34000,
			LocalDateTime.of(2026, 12, 2, 8, 58, 41))))
			.isEqualTo(new DiscordMessage("새 주문 #7", """
				**이메일** cu\\*\\*\\*@example.com
				**총액** 34,000원
				**주문 시각** 2026-12-02 08:58""", 0x2ECC71));
		assertThat(DiscordNotificationListener.message(new OrderUpdatedEvent(7, "customer@example.com", 34000, 41000)))
			.isEqualTo(new DiscordMessage("주문 수정 #7", """
				**이메일** cu\\*\\*\\*@example.com
				**총액** 34,000원 → 41,000원""", 0x3498DB));
		assertThat(DiscordNotificationListener.message(new OrderCanceledEvent(7, "customer@example.com", 34000)))
			.isEqualTo(new DiscordMessage("주문 취소 #7", """
				**이메일** cu\\*\\*\\*@example.com
				**취소 금액** 34,000원""", 0xE74C3C));
		assertThat(DiscordNotificationListener.message(
			new ShipmentsMergedEvent(LocalDate.of(2026, 12, 2), 12, 8, 412000)))
			.isEqualTo(new DiscordMessage("배송 집계 2026-12-02 마감분", """
				**주문** 12건 → **배송** 8건
				**총 주문 금액** 412,000원""", 0x8D6E63));
	}

	@Test
	@DisplayName("이메일의 마크다운 기호를 이스케이프해 Discord 굵은 글씨가 깨지지 않게 한다")
	void escapesMarkdownInEmail() {
		assertThat(DiscordNotificationListener.message(new OrderCanceledEvent(7, "a_b@example.com", 34000)).description())
			.startsWith("**이메일** a\\_\\*\\*\\*@example.com\n");
	}
}
