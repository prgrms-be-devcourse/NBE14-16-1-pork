package com.gridsandcircles.shipment.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

public final class ShipmentCutoffCalculator {

	private static final LocalTime CUTOFF_TIME = LocalTime.of(14, 0);

	private ShipmentCutoffCalculator() {
	}

	/**
	 * 한국 시간 기준 주문 접수 시각으로 주문 집계 마감일을 계산한다.
	 */
	public static LocalDate calculateCutoffDate(LocalDateTime orderedAt) {
		Objects.requireNonNull(orderedAt, "주문 접수 시각은 필수입니다.");

		if (orderedAt.toLocalTime().isBefore(CUTOFF_TIME)) {
			return orderedAt.toLocalDate();
		}

		return orderedAt.toLocalDate().plusDays(1);
	}

	/**
	 * 한국 시간 기준으로 해당 주문의 집계 마감 시각이 도래했는지 확인한다.
	 */
	public static boolean isCutoffReached(LocalDate cutoffDate, LocalDateTime now) {
		Objects.requireNonNull(cutoffDate, "주문 마감일은 필수입니다.");
		Objects.requireNonNull(now, "현재 시각은 필수입니다.");

		LocalDateTime cutoffAt = cutoffDate.atTime(CUTOFF_TIME);

		return !now.isBefore(cutoffAt);
	}
}
