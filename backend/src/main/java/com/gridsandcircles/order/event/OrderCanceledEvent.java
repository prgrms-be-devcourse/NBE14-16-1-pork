package com.gridsandcircles.order.event;

import com.gridsandcircles.order.entity.Order;

public record OrderCanceledEvent(
	Integer orderId,
	String email,
	int totalPrice
) {

	public static OrderCanceledEvent from(Order order) {
		return new OrderCanceledEvent(order.getId(), order.getEmail(), order.getTotalPrice());
	}
}
