package com.gridsandcircles.admin.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.order.entity.OrderStatus;

public record AdminOrderSearchCondition(
	String keyword,
	OrderStatus status,
	LocalDate startDate,
	LocalDate endDate
) {

	private static final char LIKE_ESCAPE = '\\';

	private static final Pattern ORDER_ID_KEYWORD = Pattern.compile("^#?(\\d{1,9})$");

	public AdminOrderSearchCondition {
		keyword = keyword == null || keyword.isBlank() ? null : keyword.strip();
		if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
			throw new BusinessException(ErrorCode.INVALID_DATE_RANGE);
		}
	}

	public static AdminOrderSearchCondition of(String keyword, String status, LocalDate startDate,
		LocalDate endDate) {
		return new AdminOrderSearchCondition(keyword, parseStatus(status), startDate, endDate);
	}

	private static OrderStatus parseStatus(String status) {
		if (status == null || status.isBlank()) {
			return null;
		}
		return Arrays.stream(OrderStatus.values())
			.filter(value -> value.name().equals(status.strip()))
			.findFirst()
			.orElseThrow(() -> new BusinessException(ErrorCode.INVALID_STATUS));
	}

	public String keywordPattern() {
		if (keyword == null) {
			return null;
		}
		String escaped = keyword.toLowerCase(Locale.ROOT)
			.replace(String.valueOf(LIKE_ESCAPE), String.valueOf(LIKE_ESCAPE) + LIKE_ESCAPE)
			.replace("%", LIKE_ESCAPE + "%")
			.replace("_", LIKE_ESCAPE + "_");
		return "%" + escaped + "%";
	}

	public Integer keywordAsOrderId() {
		if (keyword == null) {
			return null;
		}
		Matcher matcher = ORDER_ID_KEYWORD.matcher(keyword);
		return matcher.matches() ? Integer.valueOf(matcher.group(1)) : null;
	}

	public LocalDateTime createdFrom() {
		return startDate == null ? null : startDate.atStartOfDay();
	}

	public LocalDateTime createdBefore() {
		return endDate == null ? null : endDate.plusDays(1).atStartOfDay();
	}
}
