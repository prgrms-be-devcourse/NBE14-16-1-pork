package com.gridsandcircles.order.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderStatus;

import jakarta.persistence.LockModeType;

public interface OrderRepository extends JpaRepository<Order, Integer> {

	@Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
	Optional<Order> findForChangeById(Integer id);

	@EntityGraph(attributePaths = {"orderItems", "orderItems.product"})
	List<Order> findAllByEmailOrderByIdDesc(String email);

	List<Order> findAllByCutoffDateAndStatusAndShipmentIsNullOrderByIdAsc(
		LocalDate cutoffDate, OrderStatus status);

	@Query("""
		SELECT DISTINCT o.cutoffDate
		FROM Order o
		WHERE o.cutoffDate <= :cutoffDate
			AND o.status = :status
			AND o.shipment IS NULL
		ORDER BY o.cutoffDate ASC
		""")
	List<LocalDate> findDistinctCutoffDatesUpTo(
		@Param("cutoffDate") LocalDate cutoffDate,
		@Param("status") OrderStatus status);
}
