package com.gridsandcircles.admin.controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gridsandcircles.admin.dto.SalesStatisticsResponse;
import com.gridsandcircles.admin.dto.TopProductResponse;
import com.gridsandcircles.admin.service.AdminStatisticsService;
import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.global.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "관리자 통계", description = "관리자용 매출 및 상품 판매 통계 API")
@RestController
@RequestMapping("/api/v1/admin/statistics")
@RequiredArgsConstructor
public class AdminStatisticsController {

	private static final String DATE_FORMAT_PATTERN = "[0-9]{4}-[0-9]{2}-[0-9]{2}";
	private static final Pattern DATE_PATTERN = Pattern.compile(DATE_FORMAT_PATTERN);

	private final AdminStatisticsService adminStatisticsService;

	@Operation(summary = "매출 통계 조회",
		description = "취소 주문을 제외하고 주문 접수일 기준 매출과 주문 건수를 조회한다. "
			+ "조회 기간은 시작일과 종료일을 포함한 최대 366일이며 집계 단위의 기본값은 DAILY이다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "정상 조회", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "40001: 잘못된 요청, 40005: 잘못된 조회 기간",
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ApiResponse.class)))
	})
	@GetMapping(value = "/sales", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<ApiResponse<SalesStatisticsResponse>> getSales(
		@Parameter(description = "조회 시작일 (yyyy-MM-dd)", required = true,
			schema = @Schema(type = "string", format = "date", example = "2026-11-29",
				pattern = "^" + DATE_FORMAT_PATTERN + "$"))
		@RequestParam(name = "startDate") String startDate,
		@Parameter(description = "조회 종료일 (yyyy-MM-dd, 이날 포함)", required = true,
			schema = @Schema(type = "string", format = "date", example = "2026-12-01",
				pattern = "^" + DATE_FORMAT_PATTERN + "$"))
		@RequestParam(name = "endDate") String endDate,
		@Parameter(description = "집계 단위",
			schema = @Schema(type = "string", allowableValues = {"DAILY", "MONTHLY"}, defaultValue = "DAILY"))
		@RequestParam(name = "period", required = false) String period
	) {
		SalesStatisticsResponse response = adminStatisticsService.getSales(
			parseDate(startDate), parseDate(endDate), period);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	@Operation(summary = "인기 원두 TOP 3 조회",
		description = "취소 주문을 제외하고 주문 접수일 기준 상품별 판매 수량을 집계한다. "
			+ "판매량 내림차순, 상품 ID 오름차순으로 최대 3개 상품을 반환한다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "정상 조회", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "40001: 잘못된 요청, 40005: 잘못된 조회 기간",
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ApiResponse.class)))
	})
	@GetMapping(value = "/top-products", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<ApiResponse<List<TopProductResponse>>> getTopProducts(
		@Parameter(description = "조회 시작일 (yyyy-MM-dd)", required = true,
			schema = @Schema(type = "string", format = "date", example = "2026-11-29",
				pattern = "^" + DATE_FORMAT_PATTERN + "$"))
		@RequestParam(name = "startDate") String startDate,
		@Parameter(description = "조회 종료일 (yyyy-MM-dd, 이날 포함)", required = true,
			schema = @Schema(type = "string", format = "date", example = "2026-12-01",
				pattern = "^" + DATE_FORMAT_PATTERN + "$"))
		@RequestParam(name = "endDate") String endDate
	) {
		List<TopProductResponse> response = adminStatisticsService.getTopProducts(
			parseDate(startDate), parseDate(endDate));

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	private static LocalDate parseDate(String value) {
		if (value == null || !DATE_PATTERN.matcher(value).matches()) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST);
		}

		try {
			return LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
		} catch (DateTimeParseException e) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST);
		}
	}
}
