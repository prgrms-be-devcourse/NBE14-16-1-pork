package com.gridsandcircles.product.entity;

import java.util.regex.Pattern;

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

	// 화면에서 이미지로 그릴 수 있는 주소만 받는다. 프론트 검사(product-form.ts)와 같은 규칙이다
	private static final Pattern IMAGE_URL_PATTERN = Pattern.compile("^https?://\\S+$");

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
		String normalizedImageUrl = normalizeImageUrl(imageUrl);
		validate(name, price, description, normalizedImageUrl);
		this.name = name;
		this.price = price;
		this.description = description;
		this.imageUrl = normalizedImageUrl;
		this.isDeleted = false;
	}

	public void update(String name, int price, String description, String imageUrl) {
		validateNotDeleted();
		String normalizedImageUrl = normalizeImageUrl(imageUrl);
		validate(name, price, description, normalizedImageUrl);
		this.name = name;
		this.price = price;
		this.description = description;
		this.imageUrl = normalizedImageUrl;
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
		validateImageUrl(imageUrl);
	}

	/**
	 * 빈 문자열이나 공백뿐인 이미지 주소는 이미지 없음(null)으로 저장한다.
	 * 프론트도 빈칸을 null로 보내므로 API를 직접 호출해도 같은 결과가 되게 한다.
	 */
	private static String normalizeImageUrl(String imageUrl) {
		if (imageUrl == null || imageUrl.isBlank()) {
			return null;
		}
		return imageUrl;
	}

	private static void validateImageUrl(String imageUrl) {
		validateMaxLength(imageUrl, MAX_IMAGE_URL_LENGTH, "이미지 URL은");
		if (imageUrl != null && !IMAGE_URL_PATTERN.matcher(imageUrl).matches()) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST, "이미지 주소는 http:// 또는 https://로 시작해야 합니다.");
		}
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
