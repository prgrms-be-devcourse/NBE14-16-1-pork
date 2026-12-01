package com.gridsandcircles.admin.repository;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderStatus;

public interface AdminOrderRepository extends Repository<Order, Integer> {

	String SEARCH_CONDITION = """
		WHERE (:status IS NULL OR o.status = :status)
			AND (:createdFrom IS NULL OR o.createdAt >= :createdFrom)
			AND (:createdBefore IS NULL OR o.createdAt < :createdBefore)
			AND (:keywordPattern IS NULL
				OR LOWER(o.email) LIKE :keywordPattern ESCAPE '\\'
				OR o.id = :orderId
				OR EXISTS (
					SELECT 1 FROM OrderItem oi
					WHERE oi.order = o
						AND LOWER(oi.product.name) LIKE :keywordPattern ESCAPE '\\'))
		""";

	@Query(value = "SELECT o FROM Order o " + SEARCH_CONDITION,
		countQuery = "SELECT COUNT(o) FROM Order o " + SEARCH_CONDITION)
	Page<Order> search(
		@Param("keywordPattern") String keywordPattern,
		@Param("orderId") Integer orderId,
		@Param("status") OrderStatus status,
		@Param("createdFrom") LocalDateTime createdFrom,
		@Param("createdBefore") LocalDateTime createdBefore,
		Pageable pageable);
}
