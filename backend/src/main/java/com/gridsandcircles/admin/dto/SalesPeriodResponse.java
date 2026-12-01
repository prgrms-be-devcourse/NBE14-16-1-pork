package com.gridsandcircles.admin.dto;

public record SalesPeriodResponse(
	String period,
	long sales,
	long orderCount
) {
}
