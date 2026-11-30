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

import com.gridsandcircles.shipment.dto.ShipmentListResponse;
import com.gridsandcircles.shipment.service.ShipmentService;

@WebMvcTest(AdminShipmentController.class)
@ActiveProfiles("test")
class AdminShipmentControllerTest {

	private static final String URL = "/api/v1/admin/shipments";
	private static final LocalDate CUTOFF_DATE =
		LocalDate.of(2026, 11, 30);

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ShipmentService shipmentService;

	@Test
	@DisplayName("전체 배송 목록을 공통 응답 형식으로 반환한다")
	void getShipments() throws Exception {
		given(shipmentService.getShipments(null))
			.willReturn(List.of(
				createShipment(2, CUTOFF_DATE.plusDays(1), 3L),
				createShipment(1, CUTOFF_DATE, 2L)));

		mockMvc.perform(get(URL)
				.header(HttpHeaders.ORIGIN, "http://localhost:3000"))
			.andExpect(status().isOk())
			.andExpect(header().string(
				HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content").isArray())
			.andExpect(jsonPath("$.content.length()").value(2))
			.andExpect(jsonPath("$.content[0].shipmentId").value(2))
			.andExpect(jsonPath("$.content[0].email").value("customer@example.com"))
			.andExpect(jsonPath("$.content[0].address").value("서울시 강남구"))
			.andExpect(jsonPath("$.content[0].postcode").value("06133"))
			.andExpect(jsonPath("$.content[0].cutoffDate").value("2026-12-01"))
			.andExpect(jsonPath("$.content[0].orderCount").value(3))
			.andExpect(jsonPath("$.content[0].status").doesNotExist())
			.andExpect(jsonPath("$.content[1].shipmentId").value(1))
			.andExpect(jsonPath("$.content[1].orderCount").value(2));

		then(shipmentService).should().getShipments(null);
	}

	@Test
	@DisplayName("마감일 조건이 있으면 해당 날짜의 배송 목록을 반환한다")
	void getShipmentsByCutoffDate() throws Exception {
		given(shipmentService.getShipments(CUTOFF_DATE))
			.willReturn(List.of(
				createShipment(1, CUTOFF_DATE, 2L)));

		mockMvc.perform(get(URL)
				.param("cutoffDate", "2026-11-30"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content.length()").value(1))
			.andExpect(jsonPath("$.content[0].shipmentId").value(1))
			.andExpect(jsonPath("$.content[0].cutoffDate").value("2026-11-30"))
			.andExpect(jsonPath("$.content[0].orderCount").value(2));

		then(shipmentService).should().getShipments(CUTOFF_DATE);
	}

	@Test
	@DisplayName("전체 배송 목록이 비어 있으면 빈 배열을 반환한다")
	void getShipmentsEmpty() throws Exception {
		given(shipmentService.getShipments(null))
			.willReturn(List.of());

		mockMvc.perform(get(URL))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content").isArray())
			.andExpect(jsonPath("$.content.length()").value(0));

		then(shipmentService).should().getShipments(null);
	}

	@Test
	@DisplayName("마감일에 해당하는 배송이 없으면 빈 배열을 반환한다")
	void getShipmentsByCutoffDateEmpty() throws Exception {
		given(shipmentService.getShipments(CUTOFF_DATE))
			.willReturn(List.of());

		mockMvc.perform(get(URL)
				.param("cutoffDate", "2026-11-30"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content").isArray())
			.andExpect(jsonPath("$.content.length()").value(0));

		then(shipmentService).should().getShipments(CUTOFF_DATE);
	}

	@ParameterizedTest
	@ValueSource(strings = {"invalid-date", "2026/11/30", "2026-02-30"})
	@DisplayName("유효하지 않은 날짜는 HTTP 400과 40001을 반환한다")
	void getShipmentsWithInvalidCutoffDate(String invalidDate) throws Exception {
		mockMvc.perform(get(URL)
				.param("cutoffDate", invalidDate))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001))
			.andExpect(jsonPath("$.message").isNotEmpty())
			.andExpect(jsonPath("$.content").value(nullValue()));

		then(shipmentService).shouldHaveNoInteractions();
	}

	@ParameterizedTest
	@ValueSource(strings = {"http://localhost:3000", "http://localhost:5173"})
	@DisplayName("허용된 프런트엔드 주소의 CORS 요청을 허용한다")
	void corsAllowedOrigin(String origin) throws Exception {
		mockMvc.perform(options(URL)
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
	@DisplayName("허용되지 않은 주소의 CORS 요청을 거부한다")
	void corsDisallowedOrigin() throws Exception {
		mockMvc.perform(options(URL)
				.header(HttpHeaders.ORIGIN, "https://evil.example.com")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
			.andExpect(status().isForbidden())
			.andExpect(header().doesNotExist(
				HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));

		then(shipmentService).shouldHaveNoInteractions();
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
