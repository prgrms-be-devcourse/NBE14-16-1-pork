package com.gridsandcircles.shipment.event;

import java.time.LocalDate;

public record ShipmentsMergedEvent(
	LocalDate cutoffDate,
	int orderCount,
	int shipmentCount,
	long totalPrice
) {
}
