package com.gridsandcircles.shipment.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.shipment.dto.ShipmentDetailResponse;
import com.gridsandcircles.shipment.dto.ShipmentItemResponse;
import com.gridsandcircles.shipment.dto.ShipmentOrderResponse;
import com.gridsandcircles.shipment.service.ShipmentService;

@WebMvcTest(AdminShipmentController.class)
@ActiveProfiles("test")
class AdminShipmentDetailControllerTest {

	private static final String URL = "/api/v1/admin/shipments/{shipmentId}";
	private static final Integer SHIPMENT_ID = 201;
	private static final LocalDate CUTOFF_DATE = LocalDate.of(2026, 11, 30);

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ShipmentService shipmentService;

	@Test
	@DisplayName("배송 상세 정보를 공통 응답 형식으로 반환한다")
	void getShipmentDetail() throws Exception {
		List<ShipmentOrderResponse> orders = List.of(
			new ShipmentOrderResponse(101, 16000),
			new ShipmentOrderResponse(102, 21000)
		);

		List<ShipmentItemResponse> items = List.of(
			new ShipmentItemResponse(1, "Columbia Narino", 5L),
			new ShipmentItemResponse(2, "Brazil Serra Do Caparao", 1L)
		);

		given(shipmentService.getShipmentDetail(SHIPMENT_ID))
			.willReturn(createResponse(orders, items));

		mockMvc.perform(get(URL, SHIPMENT_ID)
				.header(HttpHeaders.ORIGIN, "http://localhost:3000"))
			.andExpect(status().isOk())
			.andExpect(header().string(
				HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").hasJsonPath())
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content.shipmentId").value(SHIPMENT_ID))
			.andExpect(jsonPath("$.content.email").value("customer@example.com"))
			.andExpect(jsonPath("$.content.address").value("서울시 강남구"))
			.andExpect(jsonPath("$.content.postcode").value("06133"))
			.andExpect(jsonPath("$.content.cutoffDate").value("2026-11-30"))
			.andExpect(jsonPath("$.content.orders").isArray())
			.andExpect(jsonPath("$.content.orders.length()").value(2))
			.andExpect(jsonPath("$.content.orders[0].orderId").value(101))
			.andExpect(jsonPath("$.content.orders[0].totalPrice").value(16000))
			.andExpect(jsonPath("$.content.orders[1].orderId").value(102))
			.andExpect(jsonPath("$.content.orders[1].totalPrice").value(21000))
			.andExpect(jsonPath("$.content.items").isArray())
			.andExpect(jsonPath("$.content.items.length()").value(2))
			.andExpect(jsonPath("$.content.items[0].productId").value(1))
			.andExpect(jsonPath("$.content.items[0].productName").value("Columbia Narino"))
			.andExpect(jsonPath("$.content.items[0].totalQuantity").value(5))
			.andExpect(jsonPath("$.content.items[1].productId").value(2))
			.andExpect(jsonPath("$.content.items[1].productName").value("Brazil Serra Do Caparao"))
			.andExpect(jsonPath("$.content.items[1].totalQuantity").value(1))
			.andExpect(jsonPath("$.content.status").doesNotHaveJsonPath())
			.andExpect(jsonPath("$.content.shippedAt").doesNotHaveJsonPath())
			.andExpect(jsonPath("$.content.deliveredAt").doesNotHaveJsonPath());

		then(shipmentService).should().getShipmentDetail(SHIPMENT_ID);
		then(shipmentService).shouldHaveNoMoreInteractions();
	}

	@Test
	@DisplayName("연결된 주문과 상품이 없으면 각각 빈 배열을 반환한다")
	void getShipmentDetailEmpty() throws Exception {
		given(shipmentService.getShipmentDetail(SHIPMENT_ID))
			.willReturn(createResponse(List.of(), List.of()));

		mockMvc.perform(get(URL, SHIPMENT_ID))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").hasJsonPath())
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content.shipmentId").value(SHIPMENT_ID))
			.andExpect(jsonPath("$.content.orders").isArray())
			.andExpect(jsonPath("$.content.orders.length()").value(0))
			.andExpect(jsonPath("$.content.items").isArray())
			.andExpect(jsonPath("$.content.items.length()").value(0));

		then(shipmentService).should().getShipmentDetail(SHIPMENT_ID);
	}

	@Test
	@DisplayName("존재하지 않는 배송은 HTTP 404와 40403을 반환한다")
	void getShipmentDetailNotFound() throws Exception {
		given(shipmentService.getShipmentDetail(999))
			.willThrow(new BusinessException(ErrorCode.SHIPMENT_NOT_FOUND));

		mockMvc.perform(get(URL, 999))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value(40403))
			.andExpect(jsonPath("$.message").value("배송 정보를 찾을 수 없습니다."))
			.andExpect(jsonPath("$.content").hasJsonPath())
			.andExpect(jsonPath("$.content").value(nullValue()));

		then(shipmentService).should().getShipmentDetail(999);
	}

	@ParameterizedTest
	@ValueSource(strings = {"abc", "1.5", "2147483648"})
	@DisplayName("정수로 변환할 수 없는 배송 ID는 HTTP 400과 40001을 반환한다")
	void getShipmentDetailInvalidId(String invalidId) throws Exception {
		mockMvc.perform(get(URL, invalidId))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001))
			.andExpect(jsonPath("$.message").isNotEmpty())
			.andExpect(jsonPath("$.content").hasJsonPath())
			.andExpect(jsonPath("$.content").value(nullValue()));

		then(shipmentService).shouldHaveNoInteractions();
	}

	@ParameterizedTest
	@ValueSource(strings = {"http://localhost:3000", "http://localhost:5173"})
	@DisplayName("허용된 Origin의 배송 상세 조회 CORS 요청을 허용한다")
	void corsAllowedOrigin(String origin) throws Exception {
		mockMvc.perform(options(URL, SHIPMENT_ID)
				.header(HttpHeaders.ORIGIN, origin)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
			.andExpect(status().isOk())
			.andExpect(header().string(
				HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin))
			.andExpect(header().string(
				HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString("GET")));

		then(shipmentService).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("허용되지 않은 Origin의 배송 상세 조회 CORS 요청을 거부한다")
	void corsDisallowedOrigin() throws Exception {
		mockMvc.perform(options(URL, SHIPMENT_ID)
				.header(HttpHeaders.ORIGIN, "https://evil.example.com")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
			.andExpect(status().isForbidden())
			.andExpect(header().doesNotExist(
				HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));

		then(shipmentService).shouldHaveNoInteractions();
	}

	private ShipmentDetailResponse createResponse(
		List<ShipmentOrderResponse> orders,
		List<ShipmentItemResponse> items
	) {
		return new ShipmentDetailResponse(
			SHIPMENT_ID,
			"customer@example.com",
			"서울시 강남구",
			"06133",
			CUTOFF_DATE,
			orders,
			items
		);
	}
}
