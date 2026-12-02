package com.gridsandcircles.shipment.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderCutoffCalculator;
import com.gridsandcircles.order.entity.OrderStatus;
import com.gridsandcircles.order.repository.OrderRepository;
import com.gridsandcircles.shipment.entity.Shipment;
import com.gridsandcircles.shipment.event.ShipmentsMergedEvent;
import com.gridsandcircles.shipment.repository.ShipmentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShipmentMergeService {

	private final OrderRepository orderRepository;
	private final ShipmentRepository shipmentRepository;
	private final ApplicationEventPublisher eventPublisher;

	@Transactional
	public int merge(LocalDate cutoffDate, LocalDateTime now) {
		validateCutoff(cutoffDate, now);

		List<Order> orders = orderRepository
			.findAllByCutoffDateAndStatusAndShipmentIsNullOrderByIdAsc(
				cutoffDate, OrderStatus.PENDING);

		Map<ShipmentGroupKey, Shipment> shipments = new HashMap<>();

		for (Order order : orders) {
			ShipmentGroupKey key = new ShipmentGroupKey(
				order.getEmail(),
				order.getCutoffDate(),
				order.getAddress(),
				order.getPostcode());

			Shipment shipment = shipments.computeIfAbsent(
				key, this::findOrCreateShipment);

			order.confirmShipment(shipment, now);
		}

		if (!orders.isEmpty()) {
			long totalPrice = orders.stream().mapToLong(Order::getTotalPrice).sum();
			eventPublisher.publishEvent(
				new ShipmentsMergedEvent(cutoffDate, orders.size(), shipments.size(), totalPrice));
		}
		return orders.size();
	}

	private Shipment findOrCreateShipment(ShipmentGroupKey key) {
		return shipmentRepository
			.findByEmailAndCutoffDateAndAddressAndPostcode(
				key.email(), key.cutoffDate(), key.address(), key.postcode())
			.orElseGet(() -> shipmentRepository.save(
				Shipment.builder()
					.email(key.email())
					.cutoffDate(key.cutoffDate())
					.address(key.address())
					.postcode(key.postcode())
					.build()));
	}

	private void validateCutoff(LocalDate cutoffDate, LocalDateTime now) {
		if (cutoffDate == null || now == null) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST,
				"집계 마감일과 현재 시각이 필요합니다.");
		}

		if (!OrderCutoffCalculator.isCutoffReached(cutoffDate, now)) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST,
				"아직 주문 집계 마감 시간이 되지 않았습니다.");
		}
	}

	private record ShipmentGroupKey(
		String email,
		LocalDate cutoffDate,
		String address,
		String postcode) {
	}
}
