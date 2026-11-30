package com.gridsandcircles.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gridsandcircles.order.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Integer> {
}
