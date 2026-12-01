package com.gridsandcircles.admin.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.gridsandcircles.admin.dto.AdminOrderDetailResponse;
import com.gridsandcircles.admin.dto.AdminOrderPageResponse;
import com.gridsandcircles.admin.dto.AdminOrderResponse;
import com.gridsandcircles.admin.dto.AdminOrderSearchCondition;
import com.gridsandcircles.admin.service.AdminOrderQueryService;
import com.gridsandcircles.order.entity.OrderStatus;

@WebMvcTest(AdminOrderController.class)
@ActiveProfiles("test")
class AdminOrderControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AdminOrderQueryService adminOrderQueryService;

	@Test
	@DisplayName("GET /api/v1/admin/orders - 페이지를 생략하면 1페이지를 공통 응답 형식으로 반환한다")
	void getOrdersDefaultPage() throws Exception {
		AdminOrderResponse order = new AdminOrderResponse(
			1006, LocalDateTime.of(2026, 11, 30, 15, 20), "a@email.com",
			List.of(new AdminOrderResponse.Item("Columbia Nariño", 2)),
			10000, "서울시 강남구 테헤란로 1", "06236", OrderStatus.CONFIRMED, 210);
		given(adminOrderQueryService.getOrders(1, new AdminOrderSearchCondition(null, null, null, null)))
			.willReturn(new AdminOrderPageResponse(List.of(order), 1, 10, 11, 2));

		mockMvc.perform(get("/api/v1/admin/orders"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content.page").value(1))
			.andExpect(jsonPath("$.content.size").value(10))
			.andExpect(jsonPath("$.content.totalElements").value(11))
			.andExpect(jsonPath("$.content.totalPages").value(2))
			.andExpect(jsonPath("$.content.orders[0].orderId").value(1006))
			.andExpect(jsonPath("$.content.orders[0].createdAt").exists())
			.andExpect(jsonPath("$.content.orders[0].email").value("a@email.com"))
			.andExpect(jsonPath("$.content.orders[0].items[0].productName").value("Columbia Nariño"))
			.andExpect(jsonPath("$.content.orders[0].items[0].quantity").value(2))
			.andExpect(jsonPath("$.content.orders[0].totalPrice").value(10000))
			.andExpect(jsonPath("$.content.orders[0].address").value("서울시 강남구 테헤란로 1"))
			.andExpect(jsonPath("$.content.orders[0].postcode").value("06236"))
			.andExpect(jsonPath("$.content.orders[0].status").value("CONFIRMED"))
			.andExpect(jsonPath("$.content.orders[0].shipmentId").value(210));
	}

	@Test
	@DisplayName("GET /api/v1/admin/orders?page=abc - 페이지가 숫자가 아니면 400과 40001을 반환한다")
	void getOrdersWithNonNumericPage() throws Exception {
		mockMvc.perform(get("/api/v1/admin/orders").param("page", "abc"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001));

		verify(adminOrderQueryService, never()).getOrders(anyInt(), any());
	}

	@Test
	@DisplayName("GET /api/v1/admin/orders - 검색어·상태·주문일을 검색 조건으로 넘긴다")
	void getOrdersWithSearchCondition() throws Exception {
		AdminOrderSearchCondition condition = new AdminOrderSearchCondition(
			"kim", OrderStatus.CONFIRMED, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
		given(adminOrderQueryService.getOrders(2, condition))
			.willReturn(new AdminOrderPageResponse(List.of(), 2, 10, 0, 0));

		mockMvc.perform(get("/api/v1/admin/orders")
				.param("page", "2")
				.param("keyword", "kim")
				.param("status", "CONFIRMED")
				.param("startDate", "2026-11-01")
				.param("endDate", "2026-11-30"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.content.page").value(2));

		verify(adminOrderQueryService).getOrders(2, condition);
	}

	@Test
	@DisplayName("GET /api/v1/admin/orders?status=DONE - 상태 값이 잘못되면 400과 40007을 반환한다")
	void getOrdersWithInvalidStatus() throws Exception {
		mockMvc.perform(get("/api/v1/admin/orders").param("status", "DONE"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40007));

		verify(adminOrderQueryService, never()).getOrders(anyInt(), any());
	}

	@Test
	@DisplayName("GET /api/v1/admin/orders/{orderId} - 주문 상세를 공통 응답 형식으로 반환한다")
	void getOrderDetail() throws Exception {
		AdminOrderDetailResponse detail = new AdminOrderDetailResponse(
			101, "customer@example.com", "서울특별시 강남구 테헤란로 123", "06133",
			OrderStatus.CONFIRMED, 16000, 201, LocalDate.of(2026, 11, 26),
			List.of(new AdminOrderDetailResponse.Item(1, "Columbia Nariño", 2, 5000)),
			LocalDateTime.of(2026, 11, 26, 13, 0), LocalDateTime.of(2026, 11, 26, 14, 0));
		given(adminOrderQueryService.getOrder(101)).willReturn(detail);

		mockMvc.perform(get("/api/v1/admin/orders/101"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.content.orderId").value(101))
			.andExpect(jsonPath("$.content.email").value("customer@example.com"))
			.andExpect(jsonPath("$.content.address").value("서울특별시 강남구 테헤란로 123"))
			.andExpect(jsonPath("$.content.postcode").value("06133"))
			.andExpect(jsonPath("$.content.status").value("CONFIRMED"))
			.andExpect(jsonPath("$.content.totalPrice").value(16000))
			.andExpect(jsonPath("$.content.shipmentId").value(201))
			.andExpect(jsonPath("$.content.cutoffDate").value("2026-11-26"))
			.andExpect(jsonPath("$.content.items[0].productId").value(1))
			.andExpect(jsonPath("$.content.items[0].productName").value("Columbia Nariño"))
			.andExpect(jsonPath("$.content.items[0].quantity").value(2))
			.andExpect(jsonPath("$.content.items[0].unitPrice").value(5000))
			.andExpect(jsonPath("$.content.createdAt").exists())
			.andExpect(jsonPath("$.content.updatedAt").exists());
	}

	@Test
	@DisplayName("GET /api/v1/admin/orders/abc - 주문 번호가 숫자가 아니면 400과 40001을 반환한다")
	void getOrderDetailWithNonNumericId() throws Exception {
		mockMvc.perform(get("/api/v1/admin/orders/abc"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001));

		verify(adminOrderQueryService, never()).getOrder(any());
	}
}
