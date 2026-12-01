package com.gridsandcircles.shipment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.shipment.dto.ShipmentDetailResponse;
import com.gridsandcircles.shipment.dto.ShipmentItemResponse;
import com.gridsandcircles.shipment.dto.ShipmentOrderResponse;
import com.gridsandcircles.shipment.entity.Shipment;
import com.gridsandcircles.shipment.repository.ShipmentRepository;

@ExtendWith(MockitoExtension.class)
class ShipmentDetailServiceTest {

	private static final Integer SHIPMENT_ID = 201;
	private static final LocalDate CUTOFF_DATE = LocalDate.of(2026, 11, 30);

	@Mock
	private ShipmentRepository shipmentRepository;

	@InjectMocks
	private ShipmentService shipmentService;

	@Test
	@DisplayName("배송 기본 정보와 연결 주문 및 상품별 수량을 반환한다")
	void getShipmentDetail() {
		Shipment shipment = createShipment();

		List<ShipmentOrderResponse> orders = List.of(
			new ShipmentOrderResponse(101, 16000),
			new ShipmentOrderResponse(102, 21000)
		);

		List<ShipmentItemResponse> items = List.of(
			new ShipmentItemResponse(1, "Columbia Narino", 5L),
			new ShipmentItemResponse(2, "Brazil Serra Do Caparao", 1L)
		);

		given(shipmentRepository.findById(SHIPMENT_ID))
			.willReturn(Optional.of(shipment));
		given(shipmentRepository.findShipmentOrders(SHIPMENT_ID))
			.willReturn(orders);
		given(shipmentRepository.findShipmentItems(SHIPMENT_ID))
			.willReturn(items);

		ShipmentDetailResponse result =
			shipmentService.getShipmentDetail(SHIPMENT_ID);

		ShipmentDetailResponse expected = new ShipmentDetailResponse(
			SHIPMENT_ID,
			"customer@example.com",
			"서울시 강남구",
			"06133",
			CUTOFF_DATE,
			orders,
			items
		);

		assertThat(result).isEqualTo(expected);

		then(shipmentRepository).should().findById(SHIPMENT_ID);
		then(shipmentRepository).should().findShipmentOrders(SHIPMENT_ID);
		then(shipmentRepository).should().findShipmentItems(SHIPMENT_ID);
		then(shipmentRepository).shouldHaveNoMoreInteractions();
	}

	@Test
	@DisplayName("배송에 연결된 주문과 상품이 없으면 빈 목록을 반환한다")
	void getShipmentDetailEmpty() {
		given(shipmentRepository.findById(SHIPMENT_ID))
			.willReturn(Optional.of(createShipment()));
		given(shipmentRepository.findShipmentOrders(SHIPMENT_ID))
			.willReturn(List.of());
		given(shipmentRepository.findShipmentItems(SHIPMENT_ID))
			.willReturn(List.of());

		ShipmentDetailResponse result =
			shipmentService.getShipmentDetail(SHIPMENT_ID);

		assertThat(result.shipmentId()).isEqualTo(SHIPMENT_ID);
		assertThat(result.orders()).isEmpty();
		assertThat(result.items()).isEmpty();
	}

	@Test
	@DisplayName("존재하지 않는 배송을 조회하면 SHIPMENT_NOT_FOUND 예외가 발생한다")
	void getShipmentDetailNotFound() {
		given(shipmentRepository.findById(999))
			.willReturn(Optional.empty());

		assertThatThrownBy(() -> shipmentService.getShipmentDetail(999))
			.isInstanceOf(BusinessException.class)
			.hasMessage("배송 정보를 찾을 수 없습니다.")
			.extracting("errorCode")
			.isEqualTo(ErrorCode.SHIPMENT_NOT_FOUND);

		then(shipmentRepository).should().findById(999);
		then(shipmentRepository).shouldHaveNoMoreInteractions();
	}

	private Shipment createShipment() {
		Shipment shipment = Shipment.builder()
			.email("customer@example.com")
			.address("서울시 강남구")
			.postcode("06133")
			.cutoffDate(CUTOFF_DATE)
			.build();

		ReflectionTestUtils.setField(shipment, "id", SHIPMENT_ID);

		return shipment;
	}
}
