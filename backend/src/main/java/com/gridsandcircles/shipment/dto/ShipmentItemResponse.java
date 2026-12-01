package com.gridsandcircles.shipment.dto;

public record ShipmentItemResponse(
	Integer productId,
	String productName,
	Long totalQuantity
) {
}
