package com.gridsandcircles.order.event;

import java.time.LocalDateTime;

import com.gridsandcircles.order.entity.Order;

/**
 * 주문이 생성되었음을 알리는 이벤트.
 * 주문 로직은 알림 방식(SSE, 외부 메신저 등)을 몰라도 되도록 이벤트만 발행하고, 알림은 리스너가 처리한다.
 */
public record OrderCreatedEvent(
	Integer orderId,
	String email,
	int totalPrice,
	LocalDateTime createdAt
) {

	public static OrderCreatedEvent from(Order order) {
		return new OrderCreatedEvent(order.getId(), order.getEmail(), order.getTotalPrice(), order.getCreatedAt());
	}
}
