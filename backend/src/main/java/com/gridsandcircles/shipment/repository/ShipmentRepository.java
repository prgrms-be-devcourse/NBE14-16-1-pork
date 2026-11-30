package com.gridsandcircles.shipment.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.gridsandcircles.shipment.dto.ShipmentItemResponse;
import com.gridsandcircles.shipment.dto.ShipmentListResponse;
import com.gridsandcircles.shipment.dto.ShipmentOrderResponse;
import com.gridsandcircles.shipment.entity.Shipment;

public interface ShipmentRepository extends JpaRepository<Shipment, Integer> {

	List<Shipment> findAllByCutoffDate(LocalDate cutoffDate);

	Optional<Shipment> findByEmailAndCutoffDateAndAddressAndPostcode(
		String email, LocalDate cutoffDate, String address, String postcode);

	@Query("""
		SELECT new com.gridsandcircles.shipment.dto.ShipmentListResponse(
			s.id,
			s.email,
			s.address,
			s.postcode,
			s.cutoffDate,
			COUNT(o.id)
		)
		FROM Shipment s
		LEFT JOIN com.gridsandcircles.order.entity.Order o ON o.shipment = s
		WHERE (:cutoffDate IS NULL OR s.cutoffDate = :cutoffDate)
		GROUP BY s.id, s.email, s.address, s.postcode, s.cutoffDate
		ORDER BY s.cutoffDate DESC, s.id ASC
		""")
	List<ShipmentListResponse> findShipmentList(
		@Param("cutoffDate") LocalDate cutoffDate);

	@Query("""
		SELECT new com.gridsandcircles.shipment.dto.ShipmentOrderResponse(
			o.id,
			o.totalPrice
		)
		FROM com.gridsandcircles.order.entity.Order o
		WHERE o.shipment.id = :shipmentId
		ORDER BY o.id ASC
		""")
	List<ShipmentOrderResponse> findShipmentOrders(
		@Param("shipmentId") Integer shipmentId);

	@Query("""
		SELECT new com.gridsandcircles.shipment.dto.ShipmentItemResponse(
			p.id,
			p.name,
			SUM(i.quantity)
		)
		FROM com.gridsandcircles.order.entity.OrderItem i
		JOIN i.order o
		JOIN i.product p
		WHERE o.shipment.id = :shipmentId
		GROUP BY p.id, p.name
		ORDER BY p.id ASC
		""")
	List<ShipmentItemResponse> findShipmentItems(
		@Param("shipmentId") Integer shipmentId);
}
