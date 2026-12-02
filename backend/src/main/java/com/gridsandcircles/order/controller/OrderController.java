package com.gridsandcircles.order.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gridsandcircles.global.response.ApiResponse;
import com.gridsandcircles.order.dto.OrderCreateRequest;
import com.gridsandcircles.order.dto.OrderCreateResponse;
import com.gridsandcircles.order.dto.OrderHistoryResponse;
import com.gridsandcircles.order.dto.OrderResponse;
import com.gridsandcircles.order.dto.OrderUpdateRequest;
import com.gridsandcircles.order.service.OrderService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "주문", description = "고객 주문 API")
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

	private final OrderService orderService;

	@Operation(summary = "주문 생성", description = "상품 현재 가격으로 총액을 계산해 주문을 생성한다.")
	@PostMapping
	public ResponseEntity<ApiResponse<OrderCreateResponse>> create(@Valid @RequestBody OrderCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(orderService.create(request)));
	}

	@Operation(summary = "주문 내역 조회", description = "주문할 때 입력한 이메일과 같은 주문을 최신순으로 조회한다. 없으면 빈 목록.")
	@GetMapping
	public ResponseEntity<ApiResponse<List<OrderHistoryResponse>>> getOrders(@RequestParam String email) {
		return ResponseEntity.ok(ApiResponse.ok(orderService.getOrders(email)));
	}

	@Operation(summary = "주문 상세 조회", description = "주문 당시 단가 기준으로 주문 상세를 조회한다. 없는 주문이면 40402.")
	@GetMapping("/{orderId}")
	public ResponseEntity<ApiResponse<OrderResponse>> getOrder(@PathVariable Integer orderId) {
		return ResponseEntity.ok(ApiResponse.ok(orderService.getOrder(orderId)));
	}

	@Operation(summary = "주문 수정",
		description = "집계 마감 전 주문의 상품·수량·주소를 바꾼다. 수량을 늘리거나 새로 담은 상품은 현재 가격을 적용한다.")
	@PutMapping("/{orderId}")
	public ResponseEntity<ApiResponse<OrderResponse>> update(
		@PathVariable Integer orderId, @Valid @RequestBody OrderUpdateRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(orderService.update(orderId, request)));
	}

	@Operation(summary = "주문 취소",
		description = "집계 마감 전 PENDING 주문을 CANCELED로 바꾼다. 이미 취소 40902, 마감 지남 40903, 배송 확정 40904.")
	@PatchMapping("/{orderId}")
	public ResponseEntity<ApiResponse<Void>> cancel(@PathVariable Integer orderId) {
		orderService.cancel(orderId);
		return ResponseEntity.ok(ApiResponse.ok());
	}
}
