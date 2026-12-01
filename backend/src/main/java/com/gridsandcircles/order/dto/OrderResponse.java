package com.gridsandcircles.order.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderItem;
import com.gridsandcircles.order.entity.OrderStatus;

public record OrderResponse(
	Integer orderId,
	String email,
	String address,
	String postcode,
	OrderStatus status,
	int totalPrice,
	Integer shipmentId,
	LocalDate cutoffDate,
	List<Item> items,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {

	public static OrderResponse from(Order order) {
		return new OrderResponse(
			order.getId(),
			order.getEmail(),
			order.getAddress(),
			order.getPostcode(),
			order.getStatus(),
			order.getTotalPrice(),
			order.getShipment() == null ? null : order.getShipment().getId(),
			order.getCutoffDate(),
			order.getOrderItems().stream().map(Item::from).toList(),
			order.getCreatedAt(),
			order.getUpdatedAt()
		);
	}

	public record Item(
		Integer productId,
		String productName,
		int quantity,
		int unitPrice
	) {

		static Item from(OrderItem orderItem) {
			return new Item(
				orderItem.getProduct().getId(),
				orderItem.getProduct().getName(),
				orderItem.getQuantity(),
				orderItem.getUnitPrice()
			);
		}
	}
}
