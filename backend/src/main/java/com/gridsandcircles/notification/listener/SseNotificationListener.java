package com.gridsandcircles.notification.listener;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.gridsandcircles.notification.dto.OrderCanceledNotificationResponse;
import com.gridsandcircles.notification.dto.OrderCreatedNotificationResponse;
import com.gridsandcircles.notification.dto.OrderUpdatedNotificationResponse;
import com.gridsandcircles.notification.dto.ShipmentsMergedNotificationResponse;
import com.gridsandcircles.notification.sse.SseEmitterRegistry;
import com.gridsandcircles.order.event.OrderCanceledEvent;
import com.gridsandcircles.order.event.OrderCreatedEvent;
import com.gridsandcircles.order.event.OrderUpdatedEvent;
import com.gridsandcircles.shipment.event.ShipmentsMergedEvent;

import lombok.RequiredArgsConstructor;

/**
 * 주문·배송 변경이 저장(커밋)된 뒤에만 관리자 화면에 SSE로 알린다. 롤백되면 알림도 보내지 않는다.
 * 관리자 연결이 느려도 주문 처리와 배송 집계가 기다리지 않도록 비동기로 보낸다.
 */
@Component
@RequiredArgsConstructor
public class SseNotificationListener {

	public static final String ORDER_CREATED_EVENT = "order-created";
	public static final String ORDER_UPDATED_EVENT = "order-updated";
	public static final String ORDER_CANCELED_EVENT = "order-canceled";
	public static final String SHIPMENTS_MERGED_EVENT = "shipments-merged";

	private final SseEmitterRegistry sseEmitterRegistry;

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void notifyOrderCreated(OrderCreatedEvent event) {
		sseEmitterRegistry.broadcast(ORDER_CREATED_EVENT, OrderCreatedNotificationResponse.from(event));
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void notifyOrderUpdated(OrderUpdatedEvent event) {
		sseEmitterRegistry.broadcast(ORDER_UPDATED_EVENT, OrderUpdatedNotificationResponse.from(event));
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void notifyOrderCanceled(OrderCanceledEvent event) {
		sseEmitterRegistry.broadcast(ORDER_CANCELED_EVENT, OrderCanceledNotificationResponse.from(event));
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void notifyShipmentsMerged(ShipmentsMergedEvent event) {
		sseEmitterRegistry.broadcast(SHIPMENTS_MERGED_EVENT, ShipmentsMergedNotificationResponse.from(event));
	}
}
