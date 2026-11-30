package com.gridsandcircles.shipment.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gridsandcircles.shipment.dto.ShipmentListResponse;
import com.gridsandcircles.shipment.repository.ShipmentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShipmentService {

	private final ShipmentRepository shipmentRepository;

	public List<ShipmentListResponse> getShipments(LocalDate cutoffDate) {
		return shipmentRepository.findShipmentList(cutoffDate);
	}
}
