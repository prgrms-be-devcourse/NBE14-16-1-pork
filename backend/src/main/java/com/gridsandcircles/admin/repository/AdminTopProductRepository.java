package com.gridsandcircles.admin.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.gridsandcircles.order.entity.OrderItem;

public interface AdminTopProductRepository extends Repository<OrderItem, Integer> {

	@Query("""
		SELECT p.id AS productId,
			p.name AS productName,
			SUM(oi.quantity) AS totalQuantity
		FROM OrderItem oi
		JOIN oi.order o
		JOIN oi.product p
		WHERE o.createdAt >= :createdFrom
			AND o.createdAt < :createdBefore
			AND o.status IN (
				com.gridsandcircles.order.entity.OrderStatus.PENDING,
				com.gridsandcircles.order.entity.OrderStatus.CONFIRMED)
		GROUP BY p.id, p.name
		ORDER BY SUM(oi.quantity) DESC, p.id ASC
		""")
	List<TopProductProjection> findTopProducts(
		@Param("createdFrom") LocalDateTime createdFrom,
		@Param("createdBefore") LocalDateTime createdBefore,
		Pageable pageable);
}
