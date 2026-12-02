package com.gridsandcircles.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import com.gridsandcircles.admin.dto.SalesPeriodResponse;
import com.gridsandcircles.admin.dto.SalesStatisticsResponse;
import com.gridsandcircles.admin.dto.TopProductResponse;
import com.gridsandcircles.admin.repository.AdminStatisticsRepository;
import com.gridsandcircles.admin.repository.AdminTopProductRepository;
import com.gridsandcircles.admin.repository.DailySalesProjection;
import com.gridsandcircles.admin.repository.TopProductProjection;
import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;

@ExtendWith(MockitoExtension.class)
class AdminStatisticsServiceTest {

	private static final LocalDate START_DATE = LocalDate.of(2026, 11, 29);
	private static final LocalDate END_DATE = LocalDate.of(2026, 12, 1);

	@Mock
	private AdminStatisticsRepository adminStatisticsRepository;

	@Mock
	private AdminTopProductRepository adminTopProductRepository;

	@InjectMocks
	private AdminStatisticsService adminStatisticsService;

	@Test
	@DisplayName("일별 매출을 날짜순으로 반환하고 주문이 없는 날짜는 0으로 채운다")
	void getDailySalesWithMissingDates() {
		givenSales(START_DATE, END_DATE,
			projection(END_DATE, 12000L, 1L),
			projection(START_DATE, 18000L, 2L));

		SalesStatisticsResponse result =
			adminStatisticsService.getSales(START_DATE, END_DATE, "DAILY");

		assertThat(result).isEqualTo(new SalesStatisticsResponse(
			30000L, 3L, 10000L,
			List.of(
				new SalesPeriodResponse("2026-11-29", 18000L, 2L),
				new SalesPeriodResponse("2026-11-30", 0L, 0L),
				new SalesPeriodResponse("2026-12-01", 12000L, 1L))));

		then(adminStatisticsRepository).should().findDailySales(
			START_DATE.atStartOfDay(), END_DATE.plusDays(1).atStartOfDay());

		then(adminStatisticsRepository).shouldHaveNoMoreInteractions();
	}

	@Test
	@DisplayName("월별 매출을 합산하고 주문이 없는 월을 0으로 채운다")
	void getMonthlySalesWithMissingMonths() {
		LocalDate endDate = LocalDate.of(2027, 2, 2);

		givenSales(START_DATE, endDate,
			projection(START_DATE, 5000L, 1L),
			projection(START_DATE.plusDays(1), 13000L, 1L),
			projection(END_DATE, 12000L, 1L),
			projection(endDate, 9000L, 2L));

		SalesStatisticsResponse result =
			adminStatisticsService.getSales(START_DATE, endDate, "MONTHLY");

		assertThat(result).isEqualTo(new SalesStatisticsResponse(
			39000L, 5L, 7800L,
			List.of(
				new SalesPeriodResponse("2026-11", 18000L, 2L),
				new SalesPeriodResponse("2026-12", 12000L, 1L),
				new SalesPeriodResponse("2027-01", 0L, 0L),
				new SalesPeriodResponse("2027-02", 9000L, 2L))));

		then(adminStatisticsRepository).should().findDailySales(
			START_DATE.atStartOfDay(), endDate.plusDays(1).atStartOfDay());

		then(adminStatisticsRepository).shouldHaveNoMoreInteractions();
	}

	@Test
	@DisplayName("집계 단위를 생략하면 일별로 조회한다")
	void getDailySalesByDefault() {
		givenSales(START_DATE, END_DATE,
			projection(START_DATE, 5000L, 1L));

		SalesStatisticsResponse result =
			adminStatisticsService.getSales(START_DATE, END_DATE, null);

		assertThat(result.items()).containsExactly(
			new SalesPeriodResponse("2026-11-29", 5000L, 1L),
			new SalesPeriodResponse("2026-11-30", 0L, 0L),
			new SalesPeriodResponse("2026-12-01", 0L, 0L));
	}

	@Test
	@DisplayName("주문이 없으면 모든 일별 매출과 요약 값은 0이다")
	void getDailySalesWithoutOrders() {
		givenSales(START_DATE, END_DATE);

		SalesStatisticsResponse result =
			adminStatisticsService.getSales(START_DATE, END_DATE, "DAILY");

		assertThat(result).isEqualTo(new SalesStatisticsResponse(
			0L, 0L, 0L,
			List.of(
				new SalesPeriodResponse("2026-11-29", 0L, 0L),
				new SalesPeriodResponse("2026-11-30", 0L, 0L),
				new SalesPeriodResponse("2026-12-01", 0L, 0L))));
	}

	@Test
	@DisplayName("주문이 없으면 모든 월별 매출과 요약 값은 0이다")
	void getMonthlySalesWithoutOrders() {
		givenSales(START_DATE, END_DATE);

		SalesStatisticsResponse result =
			adminStatisticsService.getSales(START_DATE, END_DATE, "MONTHLY");

		assertThat(result).isEqualTo(new SalesStatisticsResponse(
			0L, 0L, 0L,
			List.of(
				new SalesPeriodResponse("2026-11", 0L, 0L),
				new SalesPeriodResponse("2026-12", 0L, 0L))));
	}

	@Test
	@DisplayName("윤년의 2월 29일도 누락하지 않고 집계 기간에 포함한다")
	void getDailySalesAcrossLeapDay() {
		LocalDate startDate = LocalDate.of(2024, 2, 28);
		LocalDate endDate = LocalDate.of(2024, 3, 1);

		givenSales(startDate, endDate,
			projection(startDate, 5000L, 1L),
			projection(endDate, 7000L, 1L));

		SalesStatisticsResponse result =
			adminStatisticsService.getSales(startDate, endDate, "DAILY");

		assertThat(result.items()).containsExactly(
			new SalesPeriodResponse("2024-02-28", 5000L, 1L),
			new SalesPeriodResponse("2024-02-29", 0L, 0L),
			new SalesPeriodResponse("2024-03-01", 7000L, 1L));
	}

	@Test
	@DisplayName("Integer 범위를 초과하는 매출을 유지하고 평균 금액은 반올림한다")
	void getSalesWithLargeAmountAndHalfUpRounding() {
		givenSales(START_DATE, START_DATE,
			projection(START_DATE, 3000000001L, 2L));

		SalesStatisticsResponse result =
			adminStatisticsService.getSales(START_DATE, START_DATE, "DAILY");

		assertThat(result.totalSales()).isEqualTo(3000000001L);
		assertThat(result.totalOrders()).isEqualTo(2L);
		assertThat(result.averageOrderAmount()).isEqualTo(1500000001L);
	}

	@Test
	@DisplayName("평균 주문 금액의 원 미만 소수점은 반올림한다")
	void getSalesRoundsAverageDown() {
		givenSales(START_DATE, START_DATE,
			projection(START_DATE, 10000L, 3L));

		SalesStatisticsResponse result =
			adminStatisticsService.getSales(START_DATE, START_DATE, "DAILY");

		assertThat(result.averageOrderAmount()).isEqualTo(3333L);
	}

	@Test
	@DisplayName("시작일이 누락되면 40001 예외가 발생한다")
	void rejectMissingStartDate() {
		assertInvalid(null, END_DATE, "DAILY", ErrorCode.INVALID_REQUEST);
	}

	@Test
	@DisplayName("종료일이 누락되면 40001 예외가 발생한다")
	void rejectMissingEndDate() {
		assertInvalid(START_DATE, null, "DAILY", ErrorCode.INVALID_REQUEST);
	}

	@Test
	@DisplayName("시작일이 종료일보다 늦으면 40005 예외가 발생한다")
	void rejectReversedDateRange() {
		assertInvalid(END_DATE, START_DATE, "DAILY", ErrorCode.INVALID_DATE_RANGE);
	}

	@Test
	@DisplayName("시작일과 종료일을 포함한 366일의 조회는 허용한다")
	void allow366Days() {
		LocalDate startDate = LocalDate.of(2024, 1, 1);
		LocalDate endDate = LocalDate.of(2024, 12, 31);

		givenSales(startDate, endDate);

		SalesStatisticsResponse result =
			adminStatisticsService.getSales(startDate, endDate, "DAILY");

		assertThat(result.items()).hasSize(366);
		assertThat(result.items().getFirst().period()).isEqualTo("2024-01-01");
		assertThat(result.items().getLast().period()).isEqualTo("2024-12-31");
	}

	@Test
	@DisplayName("조회 기간이 366일을 초과하면 40005 예외가 발생한다")
	void reject367Days() {
		LocalDate startDate = LocalDate.of(2024, 1, 1);
		LocalDate endDate = LocalDate.of(2025, 1, 1);

		assertInvalid(startDate, endDate, "DAILY", ErrorCode.INVALID_DATE_RANGE);
	}

	@Test
	@DisplayName("종료일 다음 날을 계산할 수 없는 날짜는 조회하지 않는다")
	void rejectUnrepresentableEndDate() {
		assertInvalid(LocalDate.MAX, LocalDate.MAX, "DAILY", ErrorCode.INVALID_DATE_RANGE);
	}

	@ParameterizedTest
	@ValueSource(strings = {"WEEKLY", "daily", "", " DAILY"})
	@DisplayName("유효하지 않은 집계 단위는 40001 예외가 발생한다")
	void rejectInvalidPeriod(String period) {
		assertInvalid(START_DATE, END_DATE, period, ErrorCode.INVALID_REQUEST);
	}

	@Test
	@DisplayName("인기 원두 TOP 3를 판매량 순서 그대로 응답 DTO로 변환한다")
	void getTopProducts() {
		givenTopProducts(START_DATE, END_DATE,
			topProduct(2, "Columbia", 12L),
			topProduct(7, "Brazil", 12L),
			topProduct(4, "Ethiopia", 6L));

		List<TopProductResponse> result = adminStatisticsService.getTopProducts(START_DATE, END_DATE);

		assertThat(result).containsExactly(
			new TopProductResponse(2, "Columbia", 12L),
			new TopProductResponse(7, "Brazil", 12L),
			new TopProductResponse(4, "Ethiopia", 6L));

		then(adminTopProductRepository).should().findTopProducts(
			START_DATE.atStartOfDay(), END_DATE.plusDays(1).atStartOfDay(), PageRequest.of(0, 3));
		then(adminTopProductRepository).shouldHaveNoMoreInteractions();
		then(adminStatisticsRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("판매 상품이 3개 미만이면 조회된 상품만 반환한다")
	void getTopProductsWithFewerThanThree() {
		givenTopProducts(START_DATE, START_DATE,
			topProduct(1, "Columbia", 5L),
			topProduct(2, "Brazil", 2L));

		assertThat(adminStatisticsService.getTopProducts(START_DATE, START_DATE)).containsExactly(
			new TopProductResponse(1, "Columbia", 5L),
			new TopProductResponse(2, "Brazil", 2L));

		then(adminTopProductRepository).should().findTopProducts(
			START_DATE.atStartOfDay(), START_DATE.plusDays(1).atStartOfDay(), PageRequest.of(0, 3));
	}

	@Test
	@DisplayName("유효 판매 상품이 없으면 빈 목록을 반환한다")
	void getTopProductsWithoutSales() {
		givenTopProducts(START_DATE, END_DATE);

		assertThat(adminStatisticsService.getTopProducts(START_DATE, END_DATE)).isEmpty();
	}

	@Test
	@DisplayName("Integer 범위를 초과하는 판매량을 Long 범위로 보존한다")
	void getTopProductsWithLargeQuantity() {
		givenTopProducts(START_DATE, END_DATE, topProduct(1, "Columbia", 3_000_000_000L));

		assertThat(adminStatisticsService.getTopProducts(START_DATE, END_DATE)).containsExactly(
			new TopProductResponse(1, "Columbia", 3_000_000_000L));
	}

	@Test
	@DisplayName("인기 원두 조회 시작일 누락 시 40001 예외가 발생한다")
	void rejectTopProductsMissingStartDate() {
		assertInvalidTopProducts(null, END_DATE, ErrorCode.INVALID_REQUEST);
	}

	@Test
	@DisplayName("인기 원두 조회 종료일 누락 시 40001 예외가 발생한다")
	void rejectTopProductsMissingEndDate() {
		assertInvalidTopProducts(START_DATE, null, ErrorCode.INVALID_REQUEST);
	}

	@Test
	@DisplayName("인기 원두 조회 기간이 역전되면 40005 예외가 발생한다")
	void rejectTopProductsReversedDateRange() {
		assertInvalidTopProducts(END_DATE, START_DATE, ErrorCode.INVALID_DATE_RANGE);
	}

	@Test
	@DisplayName("인기 원두 조회는 양 끝을 포함한 366일을 허용한다")
	void allowTopProducts366Days() {
		LocalDate startDate = LocalDate.of(2024, 1, 1);
		LocalDate endDate = LocalDate.of(2024, 12, 31);
		givenTopProducts(startDate, endDate);

		assertThat(adminStatisticsService.getTopProducts(startDate, endDate)).isEmpty();

		then(adminTopProductRepository).should().findTopProducts(
			startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay(), PageRequest.of(0, 3));
	}

	@Test
	@DisplayName("인기 원두 조회 기간이 366일을 초과하면 40005 예외가 발생한다")
	void rejectTopProducts367Days() {
		assertInvalidTopProducts(
			LocalDate.of(2024, 1, 1), LocalDate.of(2025, 1, 1), ErrorCode.INVALID_DATE_RANGE);
	}

	@Test
	@DisplayName("종료일 다음 날을 계산할 수 없으면 인기 원두를 조회하지 않는다")
	void rejectTopProductsUnrepresentableEndDate() {
		assertInvalidTopProducts(LocalDate.MAX, LocalDate.MAX, ErrorCode.INVALID_DATE_RANGE);
	}

	private void givenTopProducts(LocalDate startDate, LocalDate endDate, TopProductProjection... projections) {
		given(adminTopProductRepository.findTopProducts(
			startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay(), PageRequest.of(0, 3)))
			.willReturn(List.of(projections));
	}

	private TopProductProjection topProduct(int productId, String productName, long totalQuantity) {
		TopProductProjection projection = mock(TopProductProjection.class);

		given(projection.getProductId()).willReturn(productId);
		given(projection.getProductName()).willReturn(productName);
		given(projection.getTotalQuantity()).willReturn(totalQuantity);

		return projection;
	}

	private void assertInvalidTopProducts(LocalDate startDate, LocalDate endDate, ErrorCode errorCode) {
		assertThatThrownBy(() -> adminStatisticsService.getTopProducts(startDate, endDate))
			.isInstanceOfSatisfying(BusinessException.class,
				exception -> assertThat(exception.getErrorCode()).isEqualTo(errorCode));

		then(adminTopProductRepository).shouldHaveNoInteractions();
		then(adminStatisticsRepository).shouldHaveNoInteractions();
	}

	private void givenSales(LocalDate startDate, LocalDate endDate, DailySalesProjection... projections) {
		given(adminStatisticsRepository.findDailySales(
			startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay()))
			.willReturn(List.of(projections));
	}

	private DailySalesProjection projection(LocalDate date, long sales, long orderCount) {
		DailySalesProjection projection = mock(DailySalesProjection.class);

		given(projection.getSalesDate()).willReturn(date);
		given(projection.getSales()).willReturn(sales);
		given(projection.getOrderCount()).willReturn(orderCount);

		return projection;
	}

	private void assertInvalid(LocalDate startDate, LocalDate endDate, String period, ErrorCode errorCode) {
		assertThatThrownBy(() -> adminStatisticsService.getSales(startDate, endDate, period))
			.isInstanceOfSatisfying(BusinessException.class,
				exception -> assertThat(exception.getErrorCode()).isEqualTo(errorCode));

		then(adminStatisticsRepository).shouldHaveNoInteractions();
	}
}
