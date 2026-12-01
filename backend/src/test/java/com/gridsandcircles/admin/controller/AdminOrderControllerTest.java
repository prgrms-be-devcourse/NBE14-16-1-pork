package com.gridsandcircles.admin.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.gridsandcircles.admin.dto.AdminOrderPageResponse;
import com.gridsandcircles.admin.dto.AdminOrderResponse;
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
			10000, "서울시 강남구 테헤란로 1", "06236", OrderStatus.PENDING);
		given(adminOrderQueryService.getOrders(1))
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
			.andExpect(jsonPath("$.content.orders[0].status").value("PENDING"));
	}

	@Test
	@DisplayName("GET /api/v1/admin/orders?page=abc - 페이지가 숫자가 아니면 400과 40001을 반환한다")
	void getOrdersWithNonNumericPage() throws Exception {
		mockMvc.perform(get("/api/v1/admin/orders").param("page", "abc"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001));

		verify(adminOrderQueryService, never()).getOrders(anyInt());
	}
}
