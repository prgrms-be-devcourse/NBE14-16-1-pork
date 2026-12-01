package com.gridsandcircles.order.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderStatus;

public record OrderCreateResponse(
	Integer orderId,
	String email,
	int totalPrice,
	OrderStatus status,
	Integer shipmentId,
	LocalDate cutoffDate,
	LocalDateTime createdAt
) {

	public static OrderCreateResponse from(Order order) {
		return new OrderCreateResponse(
			order.getId(),
			order.getEmail(),
			order.getTotalPrice(),
			order.getStatus(),
			order.getShipment() == null ? null : order.getShipment().getId(),
			order.getCutoffDate(),
			order.getCreatedAt()
		);
	}
}
