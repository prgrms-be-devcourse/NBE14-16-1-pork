package com.gridsandcircles.admin.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderItem;
import com.gridsandcircles.order.entity.OrderStatus;
import com.gridsandcircles.shipment.entity.Shipment;

public record AdminOrderResponse(
	Integer orderId,
	LocalDateTime createdAt,
	String email,
	List<Item> items,
	int totalPrice,
	String address,
	String postcode,
	OrderStatus status,
	Integer shipmentId
) {

	public static AdminOrderResponse from(Order order) {
		Shipment shipment = order.getShipment();
		return new AdminOrderResponse(
			order.getId(),
			order.getCreatedAt(),
			order.getEmail(),
			order.getOrderItems().stream().map(Item::from).toList(),
			order.getTotalPrice(),
			order.getAddress(),
			order.getPostcode(),
			order.getStatus(),
			shipment == null ? null : shipment.getId()
		);
	}

	public record Item(
		String productName,
		int quantity
	) {

		static Item from(OrderItem orderItem) {
			return new Item(orderItem.getProduct().getName(), orderItem.getQuantity());
		}
	}
}
