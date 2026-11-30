package com.gridsandcircles.order.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderStatus;

public interface OrderRepository extends JpaRepository<Order, Integer> {

	List<Order> findAllByCutoffDateAndStatusAndShipmentIsNullOrderByIdAsc(
		LocalDate cutoffDate, OrderStatus status);
}
