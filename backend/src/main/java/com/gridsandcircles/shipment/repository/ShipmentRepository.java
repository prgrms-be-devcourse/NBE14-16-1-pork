package com.gridsandcircles.shipment.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gridsandcircles.shipment.entity.Shipment;

public interface ShipmentRepository extends JpaRepository<Shipment, Integer> {

	List<Shipment> findAllByCutoffDate(LocalDate cutoffDate);

	Optional<Shipment> findByEmailAndCutoffDateAndAddressAndPostcode(
		String email, LocalDate cutoffDate, String address, String postcode);
}
