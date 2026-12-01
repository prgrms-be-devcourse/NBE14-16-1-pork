package com.gridsandcircles.shipment.dto;

public record ShipmentOrderResponse(
	Integer orderId,
	int totalPrice
) {
}
