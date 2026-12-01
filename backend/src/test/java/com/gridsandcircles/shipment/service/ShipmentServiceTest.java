package com.gridsandcircles.shipment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.gridsandcircles.shipment.dto.ShipmentListResponse;
import com.gridsandcircles.shipment.repository.ShipmentRepository;

@ExtendWith(MockitoExtension.class)
class ShipmentServiceTest {

	private static final LocalDate CUTOFF_DATE =
		LocalDate.of(2026, 11, 30);

	@Mock
	private ShipmentRepository shipmentRepository;

	@InjectMocks
	private ShipmentService shipmentService;

	@Test
	@DisplayName("마감일 조건이 없으면 전체 배송 목록을 반환한다")
	void getShipments() {
		List<ShipmentListResponse> expected = List.of(
			createShipment(2, CUTOFF_DATE.plusDays(1), 3L),
			createShipment(1, CUTOFF_DATE, 2L));

		given(shipmentRepository.findShipmentList(null))
			.willReturn(expected);

		List<ShipmentListResponse> result =
			shipmentService.getShipments(null);

		assertThat(result).containsExactlyElementsOf(expected);
		then(shipmentRepository).should().findShipmentList(null);
	}

	@Test
	@DisplayName("마감일 조건이 있으면 해당 날짜의 배송 목록을 반환한다")
	void getShipmentsByCutoffDate() {
		List<ShipmentListResponse> expected = List.of(
			createShipment(1, CUTOFF_DATE, 2L));

		given(shipmentRepository.findShipmentList(CUTOFF_DATE))
			.willReturn(expected);

		List<ShipmentListResponse> result =
			shipmentService.getShipments(CUTOFF_DATE);

		assertThat(result).containsExactlyElementsOf(expected);
		then(shipmentRepository).should().findShipmentList(CUTOFF_DATE);
	}

	@Test
	@DisplayName("전체 배송 목록이 비어 있으면 빈 목록을 반환한다")
	void getShipmentsEmpty() {
		given(shipmentRepository.findShipmentList(null))
			.willReturn(List.of());

		assertThat(shipmentService.getShipments(null)).isEmpty();

		then(shipmentRepository).should().findShipmentList(null);
	}

	@Test
	@DisplayName("마감일 조건에 맞는 배송이 없으면 빈 목록을 반환한다")
	void getShipmentsByCutoffDateEmpty() {
		given(shipmentRepository.findShipmentList(CUTOFF_DATE))
			.willReturn(List.of());

		assertThat(shipmentService.getShipments(CUTOFF_DATE)).isEmpty();

		then(shipmentRepository).should().findShipmentList(CUTOFF_DATE);
	}

	private ShipmentListResponse createShipment(
		Integer shipmentId, LocalDate cutoffDate, Long orderCount) {

		return new ShipmentListResponse(
			shipmentId,
			"customer@example.com",
			"서울시 강남구",
			"06133",
			cutoffDate,
			orderCount);
	}
}
