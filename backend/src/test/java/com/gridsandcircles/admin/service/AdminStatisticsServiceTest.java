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

import com.gridsandcircles.admin.dto.SalesPeriodResponse;
import com.gridsandcircles.admin.dto.SalesStatisticsResponse;
import com.gridsandcircles.admin.repository.AdminStatisticsRepository;
import com.gridsandcircles.admin.repository.DailySalesProjection;
import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;

@ExtendWith(MockitoExtension.class)
class AdminStatisticsServiceTest {

	private static final LocalDate START_DATE = LocalDate.of(2026, 11, 29);
	private static final LocalDate END_DATE = LocalDate.of(2026, 12, 1);

	@Mock
	private AdminStatisticsRepository adminStatisticsRepository;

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
