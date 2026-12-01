package com.gridsandcircles.admin.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gridsandcircles.admin.dto.AdminOrderDetailResponse;
import com.gridsandcircles.admin.dto.AdminOrderPageResponse;
import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminOrderQueryService {

	static final int PAGE_SIZE = 10;
	static final int MAX_PAGE = Integer.MAX_VALUE / PAGE_SIZE;
	private static final Sort LATEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

	private final OrderRepository orderRepository;

	public AdminOrderPageResponse getOrders(int page) {
		validatePage(page);
		Page<Order> orderPage = orderRepository.findAll(PageRequest.of(page - 1, PAGE_SIZE, LATEST_FIRST));
		return AdminOrderPageResponse.from(orderPage);
	}

	public AdminOrderDetailResponse getOrder(Integer orderId) {
		Order order = orderRepository.findById(orderId)
			.orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
		return AdminOrderDetailResponse.from(order);
	}

	private static void validatePage(int page) {
		if (page < 1 || page > MAX_PAGE) {
			throw new BusinessException(ErrorCode.INVALID_PAGE_REQUEST);
		}
	}
}
