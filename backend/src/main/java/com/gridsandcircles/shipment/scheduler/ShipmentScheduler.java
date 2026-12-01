package com.gridsandcircles.shipment.scheduler;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.gridsandcircles.order.entity.OrderCutoffCalculator;
import com.gridsandcircles.order.entity.OrderStatus;
import com.gridsandcircles.order.repository.OrderRepository;
import com.gridsandcircles.shipment.service.ShipmentMergeService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class ShipmentScheduler {

	private static final String TIME_ZONE = "Asia/Seoul";

	private final OrderRepository orderRepository;
	private final ShipmentMergeService shipmentMergeService;

	@Scheduled(cron = "0 * * * * *", zone = TIME_ZONE)
	public void runScheduledMerge() {
		LocalDateTime now = LocalDateTime.now(ZoneId.of(TIME_ZONE));
		mergeDueOrders(now);
	}

	void mergeDueOrders(LocalDateTime now) {
		LocalDate latestClosedDate = OrderCutoffCalculator
			.calculateCutoffDate(now)
			.minusDays(1);

		List<LocalDate> cutoffDates = orderRepository
			.findDistinctCutoffDatesUpTo(latestClosedDate, OrderStatus.PENDING);

		for (LocalDate cutoffDate : cutoffDates) {
			try {
				int mergedOrderCount = shipmentMergeService.merge(cutoffDate, now);

				if (mergedOrderCount > 0) {
					log.info("배송 집계 완료: cutoffDate={}, orderCount={}",
						cutoffDate, mergedOrderCount);
				}
			} catch (RuntimeException e) {
				log.error("배송 집계 실패: cutoffDate={}, exception={}",
					cutoffDate, e.getClass().getSimpleName());
			}
		}
	}
}
