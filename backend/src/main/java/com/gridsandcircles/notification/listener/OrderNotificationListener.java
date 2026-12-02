package com.gridsandcircles.notification.listener;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.gridsandcircles.notification.dto.OrderNotificationResponse;
import com.gridsandcircles.notification.sse.SseEmitterRegistry;
import com.gridsandcircles.order.event.OrderCreatedEvent;

import lombok.RequiredArgsConstructor;

/**
 * 주문이 저장(커밋)된 뒤에만 관리자에게 새 주문 알림을 보낸다. 주문이 롤백되면 알림도 보내지 않는다.
 */
@Component
@RequiredArgsConstructor
public class OrderNotificationListener {

	public static final String ORDER_CREATED_EVENT = "order-created";

	private final SseEmitterRegistry sseEmitterRegistry;

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void notifyAdmins(OrderCreatedEvent event) {
		sseEmitterRegistry.broadcast(ORDER_CREATED_EVENT, OrderNotificationResponse.from(event));
	}
}
