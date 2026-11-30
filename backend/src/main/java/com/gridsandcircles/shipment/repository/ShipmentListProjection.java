package com.gridsandcircles.shipment.repository;

import java.time.LocalDate;

public interface ShipmentListProjection {

	Integer getShipmentId();

	String getEmail();

	String getAddress();

	String getPostcode();

	LocalDate getCutoffDate();

	Long getOrderCount();
}
