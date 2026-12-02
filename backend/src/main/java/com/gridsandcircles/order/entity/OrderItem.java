package com.gridsandcircles.order.entity;

import com.gridsandcircles.global.entity.BaseTimeEntity;
import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.product.entity.Product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "order_items")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem extends BaseTimeEntity {

	static final String AMOUNT_OVERFLOW_MESSAGE = "주문 금액이 너무 큽니다. 수량을 줄여 주세요.";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "order_item_id")
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "order_id", nullable = false)
	private Order order;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "product_id", nullable = false)
	private Product product;

	@Column(nullable = false)
	private int quantity;

	@Column(nullable = false)
	private int unitPrice;

	private OrderItem(Order order, Product product, int quantity, int unitPrice) {
		this.order = order;
		this.product = product;
		this.quantity = quantity;
		this.unitPrice = unitPrice;
	}

	static OrderItem create(Order order, Product product, int quantity) {
		if (product == null) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST, "주문할 상품을 선택해 주세요.");
		}
		product.validateOrderable();
		validateQuantity(quantity);
		return new OrderItem(order, product, quantity, product.getPrice());
	}

	void increaseQuantity(int quantity) {
		validateQuantity(quantity);
		try {
			this.quantity = Math.addExact(this.quantity, quantity);
		} catch (ArithmeticException e) {
			throw new BusinessException(ErrorCode.INVALID_QUANTITY, AMOUNT_OVERFLOW_MESSAGE);
		}
	}

	void changeQuantity(int quantity) {
		validateQuantity(quantity);
		if (quantity > this.quantity) {
			product.validateOrderable();
			this.unitPrice = product.getPrice();
		}
		this.quantity = quantity;
	}

	boolean isSameProduct(Product product) {
		return this.product == product;
	}

	public int calculateAmount() {
		try {
			return Math.multiplyExact(unitPrice, quantity);
		} catch (ArithmeticException e) {
			throw new BusinessException(ErrorCode.INVALID_QUANTITY, AMOUNT_OVERFLOW_MESSAGE);
		}
	}

	private static void validateQuantity(int quantity) {
		if (quantity < 1) {
			throw new BusinessException(ErrorCode.INVALID_QUANTITY);
		}
	}
}
