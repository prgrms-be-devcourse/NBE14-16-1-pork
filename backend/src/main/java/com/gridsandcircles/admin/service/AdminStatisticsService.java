package com.gridsandcircles.admin.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gridsandcircles.admin.dto.SalesPeriodResponse;
import com.gridsandcircles.admin.dto.SalesStatisticsResponse;
import com.gridsandcircles.admin.dto.StatisticsDateRange;
import com.gridsandcircles.admin.dto.StatisticsPeriod;
import com.gridsandcircles.admin.dto.TopProductResponse;
import com.gridsandcircles.admin.repository.AdminStatisticsRepository;
import com.gridsandcircles.admin.repository.AdminTopProductRepository;
import com.gridsandcircles.admin.repository.DailySalesProjection;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminStatisticsService {

	private static final int TOP_PRODUCT_LIMIT = 3;

	private final AdminStatisticsRepository adminStatisticsRepository;
	private final AdminTopProductRepository adminTopProductRepository;

	public SalesStatisticsResponse getSales(LocalDate startDate, LocalDate endDate, String period) {
		StatisticsDateRange range = new StatisticsDateRange(startDate, endDate);
		StatisticsPeriod statisticsPeriod = StatisticsPeriod.from(period);

		List<DailySalesProjection> dailySales = adminStatisticsRepository.findDailySales(
			range.createdFrom(), range.createdBefore());

		Map<String, SalesPeriodResponse> salesByPeriod = createEmptyPeriods(range, statisticsPeriod);

		for (DailySalesProjection dailySale : dailySales) {
			String label = statisticsPeriod.format(dailySale.getSalesDate());
			SalesPeriodResponse sales = new SalesPeriodResponse(
				label, dailySale.getSales(), dailySale.getOrderCount());

			salesByPeriod.merge(label, sales, AdminStatisticsService::mergeSales);
		}

		List<SalesPeriodResponse> items = List.copyOf(salesByPeriod.values());
		long totalSales = items.stream().mapToLong(SalesPeriodResponse::sales).sum();
		long totalOrders = items.stream().mapToLong(SalesPeriodResponse::orderCount).sum();

		return new SalesStatisticsResponse(
			totalSales, totalOrders, calculateAverage(totalSales, totalOrders), items);
	}

	public List<TopProductResponse> getTopProducts(LocalDate startDate, LocalDate endDate) {
		StatisticsDateRange range = new StatisticsDateRange(startDate, endDate);

		return adminTopProductRepository.findTopProducts(
				range.createdFrom(), range.createdBefore(), PageRequest.of(0, TOP_PRODUCT_LIMIT))
			.stream()
			.map(product -> new TopProductResponse(
				product.getProductId(), product.getProductName(), product.getTotalQuantity()))
			.toList();
	}

	private static Map<String, SalesPeriodResponse> createEmptyPeriods(
		StatisticsDateRange range, StatisticsPeriod period
	) {
		Map<String, SalesPeriodResponse> salesByPeriod = new LinkedHashMap<>();

		for (LocalDate date = range.startDate(); !date.isAfter(range.endDate()); date = date.plusDays(1)) {
			String label = period.format(date);
			salesByPeriod.putIfAbsent(label, new SalesPeriodResponse(label, 0L, 0L));
		}

		return salesByPeriod;
	}

	private static SalesPeriodResponse mergeSales(SalesPeriodResponse first, SalesPeriodResponse second) {
		return new SalesPeriodResponse(
			first.period(),
			first.sales() + second.sales(),
			first.orderCount() + second.orderCount());
	}

	private static long calculateAverage(long totalSales, long totalOrders) {
		if (totalOrders == 0) {
			return 0L;
		}

		return BigDecimal.valueOf(totalSales)
			.divide(BigDecimal.valueOf(totalOrders), 0, RoundingMode.HALF_UP)
			.longValueExact();
	}
}
