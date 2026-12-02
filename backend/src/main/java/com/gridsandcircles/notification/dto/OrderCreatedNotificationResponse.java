package com.gridsandcircles.notification.dto;

import java.time.LocalDateTime;

import com.gridsandcircles.order.event.OrderCreatedEvent;

/**
 * 관리자에게 SSE로 보내는 새 주문 알림(order-created) 내용.
 */
public record OrderCreatedNotificationResponse(
	Integer orderId,
	String email,
	int totalPrice,
	LocalDateTime createdAt
) {

	public static OrderCreatedNotificationResponse from(OrderCreatedEvent event) {
		return new OrderCreatedNotificationResponse(
			event.orderId(), event.email(), event.totalPrice(), event.createdAt());
	}
}
