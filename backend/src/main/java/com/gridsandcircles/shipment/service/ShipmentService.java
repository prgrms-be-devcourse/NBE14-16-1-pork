package com.gridsandcircles.shipment.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.shipment.dto.ShipmentDetailResponse;
import com.gridsandcircles.shipment.dto.ShipmentItemResponse;
import com.gridsandcircles.shipment.dto.ShipmentListResponse;
import com.gridsandcircles.shipment.dto.ShipmentOrderResponse;
import com.gridsandcircles.shipment.entity.Shipment;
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

	public ShipmentDetailResponse getShipmentDetail(Integer shipmentId) {
		Shipment shipment = shipmentRepository.findById(shipmentId)
			.orElseThrow(() -> new BusinessException(ErrorCode.SHIPMENT_NOT_FOUND));

		List<ShipmentOrderResponse> orders =
			shipmentRepository.findShipmentOrders(shipmentId);

		List<ShipmentItemResponse> items =
			shipmentRepository.findShipmentItems(shipmentId);

		return ShipmentDetailResponse.from(shipment, orders, items);
	}
}
