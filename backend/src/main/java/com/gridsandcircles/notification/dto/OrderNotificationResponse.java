package com.gridsandcircles.notification.dto;

import java.time.LocalDateTime;

import com.gridsandcircles.order.event.OrderCreatedEvent;

/**
 * 관리자에게 SSE로 보내는 새 주문 알림 내용.
 */
public record OrderNotificationResponse(
	Integer orderId,
	String email,
	int totalPrice,
	LocalDateTime createdAt
) {

	public static OrderNotificationResponse from(OrderCreatedEvent event) {
		return new OrderNotificationResponse(event.orderId(), event.email(), event.totalPrice(), event.createdAt());
	}
}
