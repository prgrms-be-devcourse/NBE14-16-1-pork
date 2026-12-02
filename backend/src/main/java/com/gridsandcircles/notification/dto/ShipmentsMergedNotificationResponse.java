package com.gridsandcircles.notification.dto;

import java.time.LocalDate;

import com.gridsandcircles.shipment.event.ShipmentsMergedEvent;

/**
 * 관리자에게 SSE로 보내는 배송 집계 알림(shipments-merged) 내용.
 */
public record ShipmentsMergedNotificationResponse(
	LocalDate cutoffDate,
	int orderCount,
	int shipmentCount,
	long totalPrice
) {

	public static ShipmentsMergedNotificationResponse from(ShipmentsMergedEvent event) {
		return new ShipmentsMergedNotificationResponse(
			event.cutoffDate(), event.orderCount(), event.shipmentCount(), event.totalPrice());
	}
}
