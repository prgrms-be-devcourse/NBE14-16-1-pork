package com.gridsandcircles.order.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.gridsandcircles.global.entity.BaseTimeEntity;
import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.product.entity.Product;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "orders")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order extends BaseTimeEntity {

	static final int MAX_EMAIL_LENGTH = 255;
	static final int MAX_ADDRESS_LENGTH = 255;
	static final int MAX_POSTCODE_LENGTH = 30;

	private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "order_id")
	private Integer id;

	@Column(nullable = false, length = MAX_EMAIL_LENGTH)
	private String email;

	@Column(nullable = false, length = MAX_ADDRESS_LENGTH)
	private String address;

	@Column(nullable = false, length = MAX_POSTCODE_LENGTH)
	private String postcode;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 30)
	private OrderStatus status;

	@Column(nullable = false)
	private int totalPrice;

	@OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<OrderItem> orderItems = new ArrayList<>();

	private Order(String email, String address, String postcode) {
		this.email = email;
		this.address = address;
		this.postcode = postcode;
		this.status = OrderStatus.PENDING;
	}

	public static Order create(String email, String address, String postcode, List<OrderLine> orderLines) {
		validateEmail(email);
		validateRequiredText(address, MAX_ADDRESS_LENGTH, "주소");
		validateRequiredText(postcode, MAX_POSTCODE_LENGTH, "우편번호");
		validateOrderLines(orderLines);

		Order order = new Order(email, address, postcode);
		orderLines.forEach(line -> order.addItem(line.product(), line.quantity()));
		order.totalPrice = order.calculateTotalPrice();
		return order;
	}

	public List<OrderItem> getOrderItems() {
		return Collections.unmodifiableList(orderItems);
	}

	private void addItem(Product product, int quantity) {
		orderItems.stream()
			.filter(item -> item.isSameProduct(product))
			.findFirst()
			.ifPresentOrElse(
				item -> item.increaseQuantity(quantity),
				() -> orderItems.add(OrderItem.create(this, product, quantity)));
	}

	private int calculateTotalPrice() {
		try {
			return orderItems.stream()
				.mapToInt(OrderItem::calculateAmount)
				.reduce(0, Math::addExact);
		} catch (ArithmeticException e) {
			throw new BusinessException(ErrorCode.INVALID_QUANTITY, OrderItem.AMOUNT_OVERFLOW_MESSAGE);
		}
	}

	private static void validateEmail(String email) {
		if (email == null || email.length() > MAX_EMAIL_LENGTH || !EMAIL_PATTERN.matcher(email).matches()) {
			throw new BusinessException(ErrorCode.INVALID_EMAIL);
		}
	}

	private static void validateRequiredText(String value, int maxLength, String subject) {
		if (value == null || value.isBlank()) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST, subject + "를 입력해 주세요.");
		}
		if (value.length() > maxLength) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST,
				subject + "는 " + maxLength + "자 이하로 입력해 주세요.");
		}
	}

	private static void validateOrderLines(List<OrderLine> orderLines) {
		if (orderLines == null || orderLines.isEmpty() || orderLines.stream().anyMatch(Objects::isNull)) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST, "주문할 상품을 1개 이상 담아 주세요.");
		}
	}
}
