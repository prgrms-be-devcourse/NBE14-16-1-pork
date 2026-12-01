package com.gridsandcircles.shipment.dto;

import java.time.LocalDate;
import java.util.List;

import com.gridsandcircles.shipment.entity.Shipment;

public record ShipmentDetailResponse(
	Integer shipmentId,
	String email,
	String address,
	String postcode,
	LocalDate cutoffDate,
	List<ShipmentOrderResponse> orders,
	List<ShipmentItemResponse> items
) {

	public static ShipmentDetailResponse from(
		Shipment shipment,
		List<ShipmentOrderResponse> orders,
		List<ShipmentItemResponse> items
	) {
		return new ShipmentDetailResponse(
			shipment.getId(),
			shipment.getEmail(),
			shipment.getAddress(),
			shipment.getPostcode(),
			shipment.getCutoffDate(),
			orders,
			items
		);
	}
}
