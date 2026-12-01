package com.gridsandcircles.admin.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gridsandcircles.admin.dto.AdminOrderDetailResponse;
import com.gridsandcircles.admin.dto.AdminOrderPageResponse;
import com.gridsandcircles.admin.dto.AdminOrderSearchCondition;
import com.gridsandcircles.admin.service.AdminOrderQueryService;
import com.gridsandcircles.global.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "관리자 주문", description = "관리자용 주문 조회 API")
@RestController
@RequestMapping("/api/v1/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

	private final AdminOrderQueryService adminOrderQueryService;

	@Operation(summary = "주문 목록 조회",
		description = "주문을 최신순으로 10건씩 조회한다. 검색어·상태·주문일로 거를 수 있고 조건은 모두 함께 적용된다. "
			+ "page가 범위를 벗어나면 40006, 상태 값이 잘못되면 40007, 시작일이 종료일보다 늦으면 40005를 반환한다.")
	@GetMapping
	public ResponseEntity<ApiResponse<AdminOrderPageResponse>> getOrders(
		@Parameter(description = "페이지 번호 (1부터)") @RequestParam(defaultValue = "1") int page,
		@Parameter(description = "이메일·상품명 일부 또는 주문번호") @RequestParam(required = false) String keyword,
		@Parameter(description = "주문 상태 (PENDING, CONFIRMED, CANCELED)") @RequestParam(required = false) String status,
		@Parameter(description = "주문일 시작 (yyyy-MM-dd)") @RequestParam(required = false)
		@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
		@Parameter(description = "주문일 끝 (yyyy-MM-dd, 이날 포함)") @RequestParam(required = false)
		@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
	) {
		AdminOrderSearchCondition condition = AdminOrderSearchCondition.of(keyword, status, startDate, endDate);
		return ResponseEntity.ok(ApiResponse.ok(adminOrderQueryService.getOrders(page, condition)));
	}

	@Operation(summary = "주문 상세 조회",
		description = "주문 상품별 수량과 주문 단가, 배송 번호를 포함한 주문 상세를 조회한다. 없는 주문이면 40402를 반환한다.")
	@GetMapping("/{orderId}")
	public ResponseEntity<ApiResponse<AdminOrderDetailResponse>> getOrder(
		@Parameter(description = "주문 번호") @PathVariable Integer orderId
	) {
		return ResponseEntity.ok(ApiResponse.ok(adminOrderQueryService.getOrder(orderId)));
	}
}
