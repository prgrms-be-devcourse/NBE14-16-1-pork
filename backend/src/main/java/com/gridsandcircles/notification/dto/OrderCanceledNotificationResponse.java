package com.gridsandcircles.notification.dto;

import com.gridsandcircles.order.event.OrderCanceledEvent;

/**
 * 관리자에게 SSE로 보내는 주문 취소 알림(order-canceled) 내용.
 */
public record OrderCanceledNotificationResponse(
	Integer orderId,
	String email,
	int totalPrice
) {

	public static OrderCanceledNotificationResponse from(OrderCanceledEvent event) {
		return new OrderCanceledNotificationResponse(event.orderId(), event.email(), event.totalPrice());
	}
}
