package com.gridsandcircles.order.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.order.dto.OrderCreateResponse;
import com.gridsandcircles.order.dto.OrderHistoryResponse;
import com.gridsandcircles.order.dto.OrderResponse;
import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderStatus;
import com.gridsandcircles.order.service.OrderService;

@WebMvcTest(OrderController.class)
@ActiveProfiles("test")
class OrderControllerTest {

	private static final String VALID_BODY = """
		{"email":"customer@example.com","address":"서울시 강남구 테헤란로 1","postcode":"06236",
		"items":[{"productId":1,"quantity":2}]}
		""";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OrderService orderService;

	private ResultActions postOrder(String body) throws Exception {
		return mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(body));
	}

	@Test
	@DisplayName("POST /api/v1/orders - 주문을 생성하면 201과 주문 정보를 반환한다")
	void create() throws Exception {
		given(orderService.create(any())).willReturn(new OrderCreateResponse(101, "customer@example.com", 10000,
			OrderStatus.PENDING, null, LocalDate.of(2026, 11, 30), LocalDateTime.of(2026, 11, 30, 13, 0)));

		postOrder(VALID_BODY)
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.message").value(nullValue()))
			.andExpect(jsonPath("$.content.orderId").value(101))
			.andExpect(jsonPath("$.content.email").value("customer@example.com"))
			.andExpect(jsonPath("$.content.totalPrice").value(10000))
			.andExpect(jsonPath("$.content.status").value("PENDING"))
			.andExpect(jsonPath("$.content.shipmentId").value(nullValue()))
			.andExpect(jsonPath("$.content.cutoffDate").value("2026-11-30"))
			.andExpect(jsonPath("$.content.createdAt").exists());
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"{\"email\":\"a@b.com\",\"address\":\"주소\",\"postcode\":\"06236\"}",
		"{\"email\":\"a@b.com\",\"address\":\"주소\",\"postcode\":\"06236\",\"items\":[null]}",
		"{\"email\":\"a@b.com\",\"address\":\"주소\",\"postcode\":\"06236\",\"items\":[{\"quantity\":1}]}",
		"{\"email\":\"a@b.com\",\"address\":\"주소\",\"postcode\":\"06236\",\"items\":[{\"productId\":1}]}",
		"{\"email\":\"a@b.com\",\"address\":\"주소\",\"postcode\":\"06236\","
			+ "\"items\":[{\"productId\":1,\"quantity\":1.5}]}"
	})
	@DisplayName("POST /api/v1/orders - 상품 목록이나 상품 ID·수량이 없거나 수량이 소수면 400과 40001을 반환한다")
	void createWithMissingItems(String body) throws Exception {
		postOrder(body)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001));

		verify(orderService, never()).create(any());
	}

	@Test
	@DisplayName("POST /api/v1/orders - 서비스의 검증 오류는 해당 에러 코드로 반환한다")
	void createWithBusinessError() throws Exception {
		given(orderService.create(any())).willThrow(new BusinessException(ErrorCode.INVALID_EMAIL));

		postOrder(VALID_BODY)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40002));
	}

	@Test
	@DisplayName("PUT /api/v1/orders/{orderId} - 주문을 수정하면 200과 수정된 주문 상세를 반환한다")
	void update() throws Exception {
		LocalDateTime createdAt = LocalDateTime.of(2026, 11, 30, 13, 0);
		given(orderService.update(eq(101), any())).willReturn(new OrderResponse(
			101, "customer@example.com", "부산시 해운대구 센텀로 2", "48058", OrderStatus.PENDING, 27000, null,
			LocalDate.of(2026, 11, 30),
			List.of(new OrderResponse.Item(1, "Columbia Nariño", 3, 9000)), createdAt, createdAt));

		mockMvc.perform(put("/api/v1/orders/101").contentType(MediaType.APPLICATION_JSON)
				.content("{\"address\":\"부산시 해운대구 센텀로 2\",\"postcode\":\"48058\","
					+ "\"items\":[{\"productId\":1,\"quantity\":3}]}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.content.address").value("부산시 해운대구 센텀로 2"))
			.andExpect(jsonPath("$.content.totalPrice").value(27000))
			.andExpect(jsonPath("$.content.items[0].quantity").value(3))
			.andExpect(jsonPath("$.content.items[0].unitPrice").value(9000));
	}

	@Test
	@DisplayName("PUT /api/v1/orders/{orderId} - 상품 목록이 없으면 400과 40001, 수정할 수 없는 주문이면 409")
	void updateWithInvalidRequest() throws Exception {
		mockMvc.perform(put("/api/v1/orders/101").contentType(MediaType.APPLICATION_JSON)
				.content("{\"address\":\"주소\",\"postcode\":\"06236\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001));
		verify(orderService, never()).update(any(), any());

		given(orderService.update(eq(101), any())).willThrow(new BusinessException(ErrorCode.ORDER_CUTOFF_PASSED));
		mockMvc.perform(put("/api/v1/orders/101").contentType(MediaType.APPLICATION_JSON)
				.content("{\"address\":\"주소\",\"postcode\":\"06236\",\"items\":[{\"productId\":1,\"quantity\":1}]}"))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value(40903));
	}

	@Test
	@DisplayName("PATCH /api/v1/orders/{orderId} - 주문을 취소하면 200과 빈 content를 반환한다")
	void cancel() throws Exception {
		mockMvc.perform(patch("/api/v1/orders/101"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.content").value(nullValue()));

		verify(orderService).cancel(101);
	}

	@Test
	@DisplayName("PATCH /api/v1/orders/{orderId} - 취소할 수 없는 주문이면 해당 에러 코드를 반환한다")
	void cancelWithBusinessError() throws Exception {
		willThrow(new BusinessException(ErrorCode.ORDER_CUTOFF_PASSED)).given(orderService).cancel(101);
		willThrow(new BusinessException(ErrorCode.ORDER_NOT_FOUND)).given(orderService).cancel(999);

		mockMvc.perform(patch("/api/v1/orders/101"))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value(40903));
		mockMvc.perform(patch("/api/v1/orders/999"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value(40402));
	}

	@Test
	@DisplayName("PATCH /api/v1/orders/{orderId} - 다른 요청과 겹쳐 주문이 먼저 바뀌었으면 409(40904)를 반환한다")
	void cancelWithConcurrentChange() throws Exception {
		willThrow(new ObjectOptimisticLockingFailureException(Order.class, 101)).given(orderService).cancel(101);

		mockMvc.perform(patch("/api/v1/orders/101"))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value(40904));
	}

	@Test
	@DisplayName("GET /api/v1/orders/{orderId} - 주문 상세와 주문 상품 목록을 반환한다")
	void getOrder() throws Exception {
		LocalDateTime createdAt = LocalDateTime.of(2026, 11, 30, 13, 0);
		given(orderService.getOrder(101)).willReturn(new OrderResponse(
			101, "customer@example.com", "서울시 강남구 테헤란로 1", "06236", OrderStatus.CONFIRMED, 10000, 7,
			LocalDate.of(2026, 11, 30),
			List.of(new OrderResponse.Item(1, "Columbia Nariño", 2, 5000)), createdAt, createdAt));

		mockMvc.perform(get("/api/v1/orders/101"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.content.orderId").value(101))
			.andExpect(jsonPath("$.content.address").value("서울시 강남구 테헤란로 1"))
			.andExpect(jsonPath("$.content.postcode").value("06236"))
			.andExpect(jsonPath("$.content.status").value("CONFIRMED"))
			.andExpect(jsonPath("$.content.totalPrice").value(10000))
			.andExpect(jsonPath("$.content.shipmentId").value(7))
			.andExpect(jsonPath("$.content.cutoffDate").value("2026-11-30"))
			.andExpect(jsonPath("$.content.items[0].productId").value(1))
			.andExpect(jsonPath("$.content.items[0].productName").value("Columbia Nariño"))
			.andExpect(jsonPath("$.content.items[0].quantity").value(2))
			.andExpect(jsonPath("$.content.items[0].unitPrice").value(5000))
			.andExpect(jsonPath("$.content.createdAt").exists())
			.andExpect(jsonPath("$.content.updatedAt").exists());
	}

	@Test
	@DisplayName("GET /api/v1/orders/{orderId} - 없는 주문이면 404와 40402를 반환한다")
	void getOrderNotFound() throws Exception {
		given(orderService.getOrder(999)).willThrow(new BusinessException(ErrorCode.ORDER_NOT_FOUND));

		mockMvc.perform(get("/api/v1/orders/999"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value(40402));
	}

	@Test
	@DisplayName("GET /api/v1/orders/{orderId} - 주문 ID가 숫자가 아니면 400과 40001을 반환한다")
	void getOrderWithInvalidId() throws Exception {
		mockMvc.perform(get("/api/v1/orders/abc"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001));
	}

	@Test
	@DisplayName("GET /api/v1/orders?email= - 이메일의 주문 내역 목록을 반환한다")
	void getOrders() throws Exception {
		given(orderService.getOrders("customer@example.com")).willReturn(List.of(new OrderHistoryResponse(
			102, LocalDateTime.of(2026, 11, 30, 13, 0), "Columbia Nariño", 1, "서울시 강남구 테헤란로 1", 16000,
			OrderStatus.CANCELED, LocalDate.of(2026, 11, 30))));

		mockMvc.perform(get("/api/v1/orders").param("email", "customer@example.com"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value(200))
			.andExpect(jsonPath("$.content[0].orderId").value(102))
			.andExpect(jsonPath("$.content[0].createdAt").exists())
			.andExpect(jsonPath("$.content[0].representativeProductName").value("Columbia Nariño"))
			.andExpect(jsonPath("$.content[0].otherItemCount").value(1))
			.andExpect(jsonPath("$.content[0].address").value("서울시 강남구 테헤란로 1"))
			.andExpect(jsonPath("$.content[0].totalPrice").value(16000))
			.andExpect(jsonPath("$.content[0].status").value("CANCELED"))
			.andExpect(jsonPath("$.content[0].cutoffDate").value("2026-11-30"));
	}

	@Test
	@DisplayName("GET /api/v1/orders - 이메일 파라미터가 없으면 400과 40001을 반환한다")
	void getOrdersWithoutEmail() throws Exception {
		mockMvc.perform(get("/api/v1/orders"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40001));

		verify(orderService, never()).getOrders(any());
	}

	@Test
	@DisplayName("GET /api/v1/orders?email= - 이메일 형식이 틀리면 400과 40002를 반환한다")
	void getOrdersWithInvalidEmail() throws Exception {
		given(orderService.getOrders("abc")).willThrow(new BusinessException(ErrorCode.INVALID_EMAIL));

		mockMvc.perform(get("/api/v1/orders").param("email", "abc"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value(40002));
	}
}
