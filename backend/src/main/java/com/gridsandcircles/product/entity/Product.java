package com.gridsandcircles.product.entity;

import com.gridsandcircles.global.entity.BaseTimeEntity;
import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 삭제는 소프트 삭제(is_deleted)로 처리하여 기존 주문 기록이 상품을 계속 참조할 수 있게 한다.
 */
@Getter
@Entity
@Table(name = "products")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product extends BaseTimeEntity {

	public static final int MAX_NAME_LENGTH = 100;
	public static final int MAX_DESCRIPTION_LENGTH = 1000;
	public static final int MAX_IMAGE_URL_LENGTH = 500;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "product_id")
	private Integer id;

	@Column(nullable = false, length = MAX_NAME_LENGTH)
	private String name;

	@Column(nullable = false)
	private int price;

	@Column(length = MAX_DESCRIPTION_LENGTH)
	private String description;

	@Column(length = MAX_IMAGE_URL_LENGTH)
	private String imageUrl;

	@Column(name = "is_deleted", nullable = false)
	private boolean isDeleted;

	@Builder
	private Product(String name, int price, String description, String imageUrl) {
		validate(name, price, description, imageUrl);
		this.name = name;
		this.price = price;
		this.description = description;
		this.imageUrl = imageUrl;
		this.isDeleted = false;
	}

	public void update(String name, int price, String description, String imageUrl) {
		validateNotDeleted();
		validate(name, price, description, imageUrl);
		this.name = name;
		this.price = price;
		this.description = description;
		this.imageUrl = imageUrl;
	}

	/**
	 * 상품을 소프트 삭제한다.
	 * 이미 삭제된 상품은 없는 상품으로 취급한다. (상품 삭제 API 명세의 응답 코드가 40401뿐이므로)
	 */
	public void delete() {
		if (isDeleted) {
			throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
		}
		this.isDeleted = true;
	}

	public void validateOrderable() {
		validateNotDeleted();
	}

	private void validateNotDeleted() {
		if (isDeleted) {
			throw new BusinessException(ErrorCode.PRODUCT_DELETED);
		}
	}

	private static void validate(String name, int price, String description, String imageUrl) {
		validateName(name);
		validatePrice(price);
		validateMaxLength(description, MAX_DESCRIPTION_LENGTH, "상품 설명은");
		validateMaxLength(imageUrl, MAX_IMAGE_URL_LENGTH, "이미지 URL은");
	}

	private static void validateName(String name) {
		if (name == null || name.isBlank()) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST, "상품명을 입력해 주세요.");
		}
		validateMaxLength(name, MAX_NAME_LENGTH, "상품명은");
	}

	private static void validateMaxLength(String value, int maxLength, String subject) {
		if (value != null && value.length() > maxLength) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST,
				subject + " " + maxLength + "자 이하로 입력해 주세요.");
		}
	}

	private static void validatePrice(int price) {
		if (price <= 0) {
			throw new BusinessException(ErrorCode.INVALID_PRICE);
		}
	}
}
