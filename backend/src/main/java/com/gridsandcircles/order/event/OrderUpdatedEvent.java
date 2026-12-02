package com.gridsandcircles.order.event;

public record OrderUpdatedEvent(
	Integer orderId,
	String email,
	int previousTotalPrice,
	int totalPrice
) {
}
