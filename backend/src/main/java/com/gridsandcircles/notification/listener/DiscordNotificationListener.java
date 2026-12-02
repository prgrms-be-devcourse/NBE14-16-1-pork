package com.gridsandcircles.notification.listener;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.gridsandcircles.notification.discord.DiscordWebhookClient;
import com.gridsandcircles.order.event.OrderCreatedEvent;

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
	public void notifyDiscord(OrderCreatedEvent event) {
		if (!discordWebhookClient.isEnabled()) {
			return;
		}
		try {
			discordWebhookClient.send(message(event));
		} catch (RuntimeException e) {
			log.warn("Discord 주문 알림 전송 실패: orderId={}, cause={}", event.orderId(), e.getClass().getSimpleName());
		}
	}

	static String message(OrderCreatedEvent event) {
		return String.join("\n",
			"[새 주문] #" + event.orderId(),
			"이메일: " + maskEmail(event.email()),
			"총액: " + NumberFormat.getNumberInstance(Locale.KOREA).format(event.totalPrice()) + "원",
			"주문 시각: " + event.createdAt().format(CREATED_AT_FORMAT));
	}

	private static String maskEmail(String email) {
		int at = email.indexOf('@');
		String local = email.substring(0, at);
		String visible = local.substring(0, Math.min(2, local.length()));
		return visible + "***" + email.substring(at);
	}
}
