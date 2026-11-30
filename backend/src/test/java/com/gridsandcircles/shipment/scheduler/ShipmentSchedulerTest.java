package com.gridsandcircles.shipment.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.annotation.Scheduled;

import com.gridsandcircles.order.entity.OrderStatus;
import com.gridsandcircles.order.repository.OrderRepository;
import com.gridsandcircles.shipment.service.ShipmentMergeService;

@ExtendWith(MockitoExtension.class)
class ShipmentSchedulerTest {

	private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);
	private static final LocalDate YESTERDAY = TODAY.minusDays(1);
	private static final LocalDateTime CUTOFF_TIME = TODAY.atTime(14, 0);

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private ShipmentMergeService shipmentMergeService;

	@InjectMocks
	private ShipmentScheduler shipmentScheduler;

	@Test
	@DisplayName("14시 직전에는 전날까지 마감된 주문만 집계한다")
	void mergeBeforeCutoff() {
		LocalDateTime now = CUTOFF_TIME.minusSeconds(1);

		given(orderRepository.findDistinctCutoffDatesUpTo(
			YESTERDAY, OrderStatus.PENDING))
			.willReturn(List.of(YESTERDAY));

		shipmentScheduler.mergeDueOrders(now);

		verify(orderRepository).findDistinctCutoffDatesUpTo(
			YESTERDAY, OrderStatus.PENDING);
		verify(shipmentMergeService).merge(YESTERDAY, now);
	}

	@Test
	@DisplayName("14시 정각에는 당일 마감 주문도 집계한다")
	void mergeAtCutoff() {
		given(orderRepository.findDistinctCutoffDatesUpTo(
			TODAY, OrderStatus.PENDING))
			.willReturn(List.of(TODAY));

		shipmentScheduler.mergeDueOrders(CUTOFF_TIME);

		verify(orderRepository).findDistinctCutoffDatesUpTo(
			TODAY, OrderStatus.PENDING);
		verify(shipmentMergeService).merge(TODAY, CUTOFF_TIME);
	}

	@Test
	@DisplayName("누락된 집계일을 오래된 날짜부터 순서대로 처리한다")
	void mergeMissedCutoffDates() {
		LocalDateTime now = CUTOFF_TIME.plusMinutes(1);
		LocalDate olderDate = TODAY.minusDays(3);

		given(orderRepository.findDistinctCutoffDatesUpTo(
			TODAY, OrderStatus.PENDING))
			.willReturn(List.of(olderDate, YESTERDAY, TODAY));

		shipmentScheduler.mergeDueOrders(now);

		InOrder ordered = inOrder(shipmentMergeService);
		ordered.verify(shipmentMergeService).merge(olderDate, now);
		ordered.verify(shipmentMergeService).merge(YESTERDAY, now);
		ordered.verify(shipmentMergeService).merge(TODAY, now);
		ordered.verifyNoMoreInteractions();
	}

	@Test
	@DisplayName("미집계 주문이 없으면 배송 병합 서비스를 호출하지 않는다")
	void skipWhenNoDueOrders() {
		given(orderRepository.findDistinctCutoffDatesUpTo(
			TODAY, OrderStatus.PENDING))
			.willReturn(List.of());

		shipmentScheduler.mergeDueOrders(CUTOFF_TIME);

		verifyNoInteractions(shipmentMergeService);
	}

	@Test
	@DisplayName("한국 표준시 기준 매분 정각에 실행되도록 설정한다")
	void verifyScheduleConfiguration() throws NoSuchMethodException {
		Scheduled schedule = ShipmentScheduler.class
			.getDeclaredMethod("runScheduledMerge")
			.getAnnotation(Scheduled.class);

		assertThat(schedule).isNotNull();
		assertThat(schedule.cron()).isEqualTo("0 * * * * *");
		assertThat(schedule.zone()).isEqualTo("Asia/Seoul");
	}
}
