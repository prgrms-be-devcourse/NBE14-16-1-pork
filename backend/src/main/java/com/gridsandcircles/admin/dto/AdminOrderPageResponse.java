package com.gridsandcircles.admin.dto;

import java.util.List;

import org.springframework.data.domain.Page;

import com.gridsandcircles.order.entity.Order;

public record AdminOrderPageResponse(
	List<AdminOrderResponse> orders,
	int page,
	int size,
	long totalElements,
	int totalPages
) {

	public static AdminOrderPageResponse from(Page<Order> orderPage) {
		return new AdminOrderPageResponse(
			orderPage.getContent().stream().map(AdminOrderResponse::from).toList(),
			orderPage.getNumber() + 1,
			orderPage.getSize(),
			orderPage.getTotalElements(),
			orderPage.getTotalPages()
		);
	}
}
