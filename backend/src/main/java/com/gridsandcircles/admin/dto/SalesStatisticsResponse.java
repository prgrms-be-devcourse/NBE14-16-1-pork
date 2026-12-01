package com.gridsandcircles.admin.dto;

import java.util.List;

public record SalesStatisticsResponse(
	long totalSales,
	long totalOrders,
	long averageOrderAmount,
	List<SalesPeriodResponse> items
) {
}
