package com.gridsandcircles.order.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.gridsandcircles.global.entity.BaseTimeEntity;
import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.shipment.entity.Shipment;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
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
	private static final Pattern POSTCODE_PATTERN = Pattern.compile("^\\d{5}$");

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

	@Column(name = "cutoff_date", nullable = false, updatable = false)
	private LocalDate cutoffDate;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "shipment_id")
	private Shipment shipment;

	@Version
	@ColumnDefault("0")
	@Column(nullable = false)
	private long version;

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
		validatePostcode(postcode);
		validateOrderLines(orderLines);

		Order order = new Order(email, address, postcode);
		orderLines.forEach(line -> order.addItem(line.product(), line.quantity()));
		order.totalPrice = order.calculateTotalPrice();
		return order;
	}

	public List<OrderItem> getOrderItems() {
		return Collections.unmodifiableList(orderItems);
	}

	public void confirmShipment(Shipment shipment, LocalDateTime now) {
		if (status != OrderStatus.PENDING || this.shipment != null) {
			throw new BusinessException(ErrorCode.INVALID_ORDER_STATUS);
		}

		if (shipment == null || now == null) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST);
		}

		if (cutoffDate == null || !OrderCutoffCalculator.isCutoffReached(cutoffDate, now)) {
			throw new BusinessException(
				ErrorCode.INVALID_ORDER_STATUS, "아직 주문 집계 마감 시간이 지나지 않았습니다.");
		}

		if (!Objects.equals(email, shipment.getEmail())
			|| !Objects.equals(address, shipment.getAddress())
			|| !Objects.equals(postcode, shipment.getPostcode())
			|| !Objects.equals(cutoffDate, shipment.getCutoffDate())) {
			throw new BusinessException(
				ErrorCode.INVALID_REQUEST, "주문과 배송 그룹의 정보가 일치하지 않습니다.");
		}

		this.shipment = shipment;
		this.status = OrderStatus.CONFIRMED;
	}

	public void update(String address, String postcode, List<OrderLine> orderLines, LocalDateTime now) {
		validateChangeable(now);
		validateRequiredText(address, MAX_ADDRESS_LENGTH, "주소");
		validatePostcode(postcode);
		validateOrderLines(orderLines);

		Map<Integer, OrderLine> lines = mergeLines(orderLines);
		orderItems.removeIf(item -> !lines.containsKey(item.getProduct().getId()));
		lines.values().forEach(this::changeItem);

		this.address = address;
		this.postcode = postcode;
		this.totalPrice = calculateTotalPrice();
		markUpdated(now);
	}

	public void cancel(LocalDateTime now) {
		validateChangeable(now);
		this.status = OrderStatus.CANCELED;
	}

	private void validateChangeable(LocalDateTime now) {
		if (status == OrderStatus.CANCELED) {
			throw new BusinessException(ErrorCode.ORDER_ALREADY_CANCELED);
		}
		if (status != OrderStatus.PENDING || shipment != null) {
			throw new BusinessException(ErrorCode.INVALID_ORDER_STATUS);
		}
		if (OrderCutoffCalculator.isCutoffReached(cutoffDate, now)) {
			throw new BusinessException(ErrorCode.ORDER_CUTOFF_PASSED);
		}
	}

	private static Map<Integer, OrderLine> mergeLines(List<OrderLine> orderLines) {
		Map<Integer, OrderLine> lines = new LinkedHashMap<>();
		for (OrderLine line : orderLines) {
			if (line.quantity() < 1) {
				throw new BusinessException(ErrorCode.INVALID_QUANTITY);
			}
			lines.merge(line.product().getId(), line, Order::addQuantity);
		}
		return lines;
	}

	private static OrderLine addQuantity(OrderLine left, OrderLine right) {
		try {
			return new OrderLine(left.product(), Math.addExact(left.quantity(), right.quantity()));
		} catch (ArithmeticException e) {
			throw new BusinessException(ErrorCode.INVALID_QUANTITY, OrderItem.AMOUNT_OVERFLOW_MESSAGE);
		}
	}

	private void changeItem(OrderLine line) {
		orderItems.stream()
			.filter(item -> Objects.equals(item.getProduct().getId(), line.product().getId()))
			.findFirst()
			.ifPresentOrElse(
				item -> item.changeQuantity(line.quantity()),
				() -> orderItems.add(OrderItem.create(this, line.product(), line.quantity())));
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

	public static void validateEmail(String email) {
		if (email == null || email.length() > MAX_EMAIL_LENGTH || !EMAIL_PATTERN.matcher(email).matches()) {
			throw new BusinessException(ErrorCode.INVALID_EMAIL);
		}
	}

	private static void validatePostcode(String postcode) {
		if (postcode == null || !POSTCODE_PATTERN.matcher(postcode).matches()) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST, "우편번호는 5자리 숫자여야 합니다.");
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

	@PrePersist
	private void assignCutoffDate() {
		this.cutoffDate = OrderCutoffCalculator.calculateCutoffDate(getCreatedAt());
	}
}
