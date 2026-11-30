package com.gridsandcircles.shipment.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShipmentCutoffCalculatorTest {

	@ParameterizedTest
	@CsvSource({
		"2026-11-30T00:00:00, 2026-11-30",
		"2026-11-30T13:59:59, 2026-11-30",
		"2026-11-30T13:59:59.999999999, 2026-11-30",
		"2026-11-30T14:00:00, 2026-12-01",
		"2026-11-30T14:00:01, 2026-12-01",
		"2026-11-30T23:59:59, 2026-12-01",
		"2026-12-31T14:00:00, 2027-01-01"
	})
	@DisplayName("오후 2시를 기준으로 주문 집계 마감일을 계산한다")
	void calculateCutoffDate(String orderedAt, String expected) {
		LocalDate result = ShipmentCutoffCalculator.calculateCutoffDate(
			LocalDateTime.parse(orderedAt));

		assertThat(result).isEqualTo(LocalDate.parse(expected));
	}

	@ParameterizedTest
	@CsvSource({
		"2026-11-30, 2026-11-30T13:59:59, false",
		"2026-11-30, 2026-11-30T14:00:00, true",
		"2026-11-30, 2026-11-30T14:00:01, true",
		"2026-11-30, 2026-12-01T09:00:00, true"
	})
	@DisplayName("주문 집계 마감 시각의 도래 여부를 확인한다")
	void isCutoffReached(String cutoffDate, String now, boolean expected) {
		boolean result = ShipmentCutoffCalculator.isCutoffReached(
			LocalDate.parse(cutoffDate),
			LocalDateTime.parse(now));

		assertThat(result).isEqualTo(expected);
	}
}
