package com.gridsandcircles.admin.dto;

import java.time.LocalDate;
import java.time.YearMonth;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;

public enum StatisticsPeriod {

	DAILY,
	MONTHLY;

	public static StatisticsPeriod from(String value) {
		if (value == null) {
			return DAILY;
		}

		try {
			return valueOf(value);
		} catch (IllegalArgumentException e) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST);
		}
	}

	public String format(LocalDate date) {
		return switch (this) {
			case DAILY -> date.toString();
			case MONTHLY -> YearMonth.from(date).toString();
		};
	}
}
