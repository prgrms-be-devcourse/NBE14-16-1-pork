package com.gridsandcircles.order.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderItem;
import com.gridsandcircles.order.entity.OrderStatus;

public record OrderHistoryResponse(
	Integer orderId,
	LocalDateTime createdAt,
	String representativeProductName,
	int otherItemCount,
	String address,
	int totalPrice,
	OrderStatus status,
	LocalDate cutoffDate
) {

	public static OrderHistoryResponse from(Order order) {
		List<OrderItem> items = order.getOrderItems();
		OrderItem representative = items.stream()
			.min(Comparator.comparing(OrderItem::getId))
			.orElseThrow();
		return new OrderHistoryResponse(
			order.getId(),
			order.getCreatedAt(),
			representative.getProduct().getName(),
			items.size() - 1,
			order.getAddress(),
			order.getTotalPrice(),
			order.getStatus(),
			order.getCutoffDate()
		);
	}
}
