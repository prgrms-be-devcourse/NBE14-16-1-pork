package com.gridsandcircles.order.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gridsandcircles.BackendApplication;
import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.order.dto.OrderCreateRequest;
import com.gridsandcircles.order.dto.OrderCreateResponse;
import com.gridsandcircles.order.dto.OrderHistoryResponse;
import com.gridsandcircles.order.dto.OrderResponse;
import com.gridsandcircles.order.dto.OrderUpdateRequest;
import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderLine;
import com.gridsandcircles.order.event.OrderCanceledEvent;
import com.gridsandcircles.order.event.OrderCreatedEvent;
import com.gridsandcircles.order.event.OrderUpdatedEvent;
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
	private final ApplicationEventPublisher eventPublisher;

	public OrderCreateResponse create(OrderCreateRequest request) {
		Order order = Order.create(
			request.email(), request.address(), request.postcode(), toOrderLines(request.items()));
		Order savedOrder = orderRepository.save(order);
		// 알림은 리스너가 주문 저장(커밋) 뒤에 처리한다
		eventPublisher.publishEvent(OrderCreatedEvent.from(savedOrder));
		return OrderCreateResponse.from(savedOrder);
	}

	public OrderResponse update(Integer orderId, OrderUpdateRequest request) {
		return update(orderId, request, LocalDateTime.now(BackendApplication.TIME_ZONE));
	}

	OrderResponse update(Integer orderId, OrderUpdateRequest request, LocalDateTime now) {
		Order order = findOrderForChange(orderId);
		int previousTotalPrice = order.getTotalPrice();
		order.update(request.address(), request.postcode(), toOrderLines(request.items()), now);
		orderRepository.flush();
		eventPublisher.publishEvent(
			new OrderUpdatedEvent(order.getId(), order.getEmail(), previousTotalPrice, order.getTotalPrice()));
		return OrderResponse.from(order);
	}

	public void cancel(Integer orderId) {
		cancel(orderId, LocalDateTime.now(BackendApplication.TIME_ZONE));
	}

	void cancel(Integer orderId, LocalDateTime now) {
		Order order = findOrderForChange(orderId);
		order.cancel(now);
		eventPublisher.publishEvent(OrderCanceledEvent.from(order));
	}

	@Transactional(readOnly = true)
	public OrderResponse getOrder(Integer orderId) {
		return OrderResponse.from(findOrder(orderId));
	}

	private Order findOrder(Integer orderId) {
		return orderRepository.findById(orderId)
			.orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
	}

	private Order findOrderForChange(Integer orderId) {
		return orderRepository.findForChangeById(orderId)
			.orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
	}

	private List<OrderLine> toOrderLines(List<OrderCreateRequest.Item> items) {
		return items.stream()
			.map(item -> new OrderLine(findProduct(item.productId()), item.quantity()))
			.toList();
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
