package com.gridsandcircles.order.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.order.dto.OrderCreateRequest;
import com.gridsandcircles.order.dto.OrderCreateResponse;
import com.gridsandcircles.order.dto.OrderHistoryResponse;
import com.gridsandcircles.order.dto.OrderResponse;
import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderLine;
import com.gridsandcircles.order.repository.OrderRepository;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderService {

	private final OrderRepository orderRepository;
	private final ProductRepository productRepository;

	public OrderCreateResponse create(OrderCreateRequest request) {
		List<OrderLine> orderLines = request.items().stream()
			.map(item -> new OrderLine(findProduct(item.productId()), item.quantity()))
			.toList();
		Order order = Order.create(request.email(), request.address(), request.postcode(), orderLines);
		return OrderCreateResponse.from(orderRepository.save(order));
	}

	@Transactional(readOnly = true)
	public OrderResponse getOrder(Integer orderId) {
		Order order = orderRepository.findById(orderId)
			.orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
		return OrderResponse.from(order);
	}

	@Transactional(readOnly = true)
	public List<OrderHistoryResponse> getOrders(String email) {
		Order.validateEmail(email);
		return orderRepository.findAllByEmailOrderByIdDesc(email).stream()
			.map(OrderHistoryResponse::from)
			.toList();
	}

	private Product findProduct(Integer productId) {
		return productRepository.findById(productId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
	}
}
