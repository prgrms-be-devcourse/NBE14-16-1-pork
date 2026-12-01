package com.gridsandcircles.shipment.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gridsandcircles.global.response.ApiResponse;
import com.gridsandcircles.shipment.dto.ShipmentDetailResponse;
import com.gridsandcircles.shipment.dto.ShipmentListResponse;
import com.gridsandcircles.shipment.service.ShipmentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "관리자 배송", description = "관리자용 배송 조회 API")
@RestController
@RequestMapping("/api/v1/admin/shipments")
@RequiredArgsConstructor
public class AdminShipmentController {

	private final ShipmentService shipmentService;

	@Operation(summary = "배송 목록 조회", description = "마감일 조건으로 배송 목록과 연결된 주문 개수를 조회한다.")
	@GetMapping
	public ResponseEntity<ApiResponse<List<ShipmentListResponse>>> getShipments(
		@RequestParam(name = "cutoffDate", required = false)
		@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cutoffDate
	) {
		return ResponseEntity.ok(
			ApiResponse.ok(shipmentService.getShipments(cutoffDate)));
	}

	@Operation(summary = "배송 상세 조회", description = "배송에 연결된 주문과 상품별 합산 수량을 조회한다.")
	@GetMapping("/{shipmentId}")
	public ResponseEntity<ApiResponse<ShipmentDetailResponse>> getShipmentDetail(
		@PathVariable("shipmentId") Integer shipmentId
	) {
		return ResponseEntity.ok(
			ApiResponse.ok(shipmentService.getShipmentDetail(shipmentId)));
	}
}
