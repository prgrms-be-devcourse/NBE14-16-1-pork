package com.gridsandcircles.admin.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;

public record StatisticsDateRange(
	LocalDate startDate,
	LocalDate endDate
) {

	private static final int MAX_DAYS = 366;

	public StatisticsDateRange {
		if (startDate == null || endDate == null) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST);
		}

		if (startDate.isAfter(endDate)
			|| ChronoUnit.DAYS.between(startDate, endDate) + 1 > MAX_DAYS
			|| endDate.equals(LocalDate.MAX)) {
			throw new BusinessException(ErrorCode.INVALID_DATE_RANGE);
		}
	}

	public LocalDateTime createdFrom() {
		return startDate.atStartOfDay();
	}

	public LocalDateTime createdBefore() {
		return endDate.plusDays(1).atStartOfDay();
	}
}
