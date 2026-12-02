package com.gridsandcircles.notification.dto;

import com.gridsandcircles.order.event.OrderUpdatedEvent;

/**
 * 관리자에게 SSE로 보내는 주문 수정 알림(order-updated) 내용.
 */
public record OrderUpdatedNotificationResponse(
	Integer orderId,
	String email,
	int previousTotalPrice,
	int totalPrice
) {

	public static OrderUpdatedNotificationResponse from(OrderUpdatedEvent event) {
		return new OrderUpdatedNotificationResponse(
			event.orderId(), event.email(), event.previousTotalPrice(), event.totalPrice());
	}
}
