package com.gridsandcircles.shipment.dto;

import java.time.LocalDate;

public record ShipmentListResponse(
	Integer shipmentId,
	String email,
	String address,
	String postcode,
	LocalDate cutoffDate,
	Long orderCount
) {
}
