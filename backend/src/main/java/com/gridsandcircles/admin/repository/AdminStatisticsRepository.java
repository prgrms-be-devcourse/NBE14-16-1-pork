package com.gridsandcircles.admin.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.gridsandcircles.order.entity.Order;

public interface AdminStatisticsRepository extends Repository<Order, Integer> {

	@Query("""
		SELECT CAST(o.createdAt AS LocalDate) AS salesDate,
			SUM(o.totalPrice) AS sales,
			COUNT(o) AS orderCount
		FROM Order o
		WHERE o.createdAt >= :createdFrom
			AND o.createdAt < :createdBefore
			AND o.status IN (
				com.gridsandcircles.order.entity.OrderStatus.PENDING,
				com.gridsandcircles.order.entity.OrderStatus.CONFIRMED)
		GROUP BY CAST(o.createdAt AS LocalDate)
		ORDER BY CAST(o.createdAt AS LocalDate) ASC
		""")
	List<DailySalesProjection> findDailySales(
		@Param("createdFrom") LocalDateTime createdFrom,
		@Param("createdBefore") LocalDateTime createdBefore);
}
