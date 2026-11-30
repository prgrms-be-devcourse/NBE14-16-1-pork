package com.gridsandcircles.shipment.entity;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;

class ShipmentTest {

	private Shipment.ShipmentBuilder validBuilder() {
		return Shipment.builder()
			.email("customer@example.com")
			.address("서울특별시 강남구")
			.postcode("06133")
			.cutoffDate(LocalDate.of(2026, 11, 30));
	}

	private void assertInvalid(Runnable action) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_REQUEST);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {" "})
	@DisplayName("필수 문자열이 비어 있으면 배송을 생성할 수 없다")
	void createWithInvalidText(String value) {
		assertInvalid(() -> validBuilder().email(value).build());
		assertInvalid(() -> validBuilder().address(value).build());
		assertInvalid(() -> validBuilder().postcode(value).build());
	}

	@Test
	@DisplayName("필드의 최대 길이를 초과하면 배송을 생성할 수 없다")
	void createWithOverlongText() {
		assertInvalid(() -> validBuilder().email("a".repeat(256)).build());
		assertInvalid(() -> validBuilder().address("가".repeat(256)).build());
		assertInvalid(() -> validBuilder().postcode("1".repeat(31)).build());
	}

	@Test
	@DisplayName("주문 마감일이 없으면 배송을 생성할 수 없다")
	void createWithoutCutoffDate() {
		assertInvalid(() -> validBuilder().cutoffDate(null).build());
	}
}
