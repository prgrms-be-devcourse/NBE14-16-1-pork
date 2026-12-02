package com.gridsandcircles.notification.listener;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.gridsandcircles.notification.discord.DiscordWebhookClient;
import com.gridsandcircles.order.event.OrderCanceledEvent;
import com.gridsandcircles.order.event.OrderCreatedEvent;
import com.gridsandcircles.order.event.OrderUpdatedEvent;
import com.gridsandcircles.shipment.event.ShipmentsMergedEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiscordNotificationListener {

	private static final DateTimeFormatter CREATED_AT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

	private final DiscordWebhookClient discordWebhookClient;

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onOrderCreated(OrderCreatedEvent event) {
		send("orderCreated", message(event));
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onOrderUpdated(OrderUpdatedEvent event) {
		send("orderUpdated", message(event));
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onOrderCanceled(OrderCanceledEvent event) {
		send("orderCanceled", message(event));
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onShipmentsMerged(ShipmentsMergedEvent event) {
		send("shipmentsMerged", message(event));
	}

	static String message(OrderCreatedEvent event) {
		return String.join("\n",
			"[새 주문] #" + event.orderId(),
			"이메일: " + maskEmail(event.email()),
			"총액: " + won(event.totalPrice()),
			"주문 시각: " + event.createdAt().format(CREATED_AT_FORMAT));
	}

	static String message(OrderUpdatedEvent event) {
		return String.join("\n",
			"[주문 수정] #" + event.orderId(),
			"이메일: " + maskEmail(event.email()),
			"총액: " + won(event.previousTotalPrice()) + " → " + won(event.totalPrice()));
	}

	static String message(OrderCanceledEvent event) {
		return String.join("\n",
			"[주문 취소] #" + event.orderId(),
			"이메일: " + maskEmail(event.email()),
			"취소 금액: " + won(event.totalPrice()));
	}

	static String message(ShipmentsMergedEvent event) {
		return String.join("\n",
			"[배송 집계] " + event.cutoffDate() + " 마감분",
			"주문 " + event.orderCount() + "건 → 배송 " + event.shipmentCount() + "건",
			"총 주문 금액: " + won(event.totalPrice()));
	}

	private void send(String type, String content) {
		if (!discordWebhookClient.isEnabled()) {
			return;
		}
		try {
			discordWebhookClient.send(content);
		} catch (RuntimeException e) {
			log.warn("Discord 알림 전송 실패: type={}, cause={}", type, e.getClass().getSimpleName());
		}
	}

	private static String won(long amount) {
		return NumberFormat.getNumberInstance(Locale.KOREA).format(amount) + "원";
	}

	private static String maskEmail(String email) {
		int at = email.indexOf('@');
		String local = email.substring(0, at);
		String visible = local.substring(0, Math.min(2, local.length()));
		return visible + "***" + email.substring(at);
	}
}
