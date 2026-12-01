package com.gridsandcircles.admin.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.order.entity.OrderStatus;

class AdminOrderSearchConditionTest {

	@Test
	@DisplayName("상태 값이 PENDING, CONFIRMED, CANCELED가 아니면 40007 예외가 발생한다")
	void invalidStatus() {
		assertThat(AdminOrderSearchCondition.of(null, "CONFIRMED", null, null).status())
			.isEqualTo(OrderStatus.CONFIRMED);
		assertThatThrownBy(() -> AdminOrderSearchCondition.of(null, "confirmed", null, null))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_STATUS);
	}

	@Test
	@DisplayName("시작일이 종료일보다 늦으면 40005 예외가 발생한다")
	void invalidDateRange() {
		LocalDate day = LocalDate.of(2026, 11, 30);

		assertThatThrownBy(() -> AdminOrderSearchCondition.of(null, null, day.plusDays(1), day))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.INVALID_DATE_RANGE);
	}

	@Test
	@DisplayName("공백뿐인 검색어와 상태는 조건이 없는 것으로 본다")
	void blankValuesAreIgnored() {
		AdminOrderSearchCondition condition = AdminOrderSearchCondition.of("  ", " ", null, null);

		assertThat(condition.keywordPattern()).isNull();
		assertThat(condition.keywordAsOrderId()).isNull();
		assertThat(condition.status()).isNull();
	}

	@Test
	@DisplayName("검색어가 #이 붙거나 앞에 0이 있는 9자리 이하 숫자면 주문번호로 본다")
	void keywordAsOrderId() {
		assertThat(keyword("1006").keywordAsOrderId()).isEqualTo(1006);
		assertThat(keyword("#0001006").keywordAsOrderId()).isEqualTo(1006);
		assertThat(keyword("1234567890").keywordAsOrderId()).isNull();
		assertThat(keyword("#").keywordAsOrderId()).isNull();
		assertThat(keyword("kim1006").keywordAsOrderId()).isNull();
	}

	private static AdminOrderSearchCondition keyword(String keyword) {
		return AdminOrderSearchCondition.of(keyword, null, null, null);
	}
}
