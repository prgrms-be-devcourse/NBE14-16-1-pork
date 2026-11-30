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

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "product_id")
	private Integer id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false)
	private int price;

	@Column(length = 1000)
	private String description;

	@Column(length = 500)
	private String imageUrl;

	@Column(name = "is_deleted", nullable = false)
	private boolean isDeleted;

	@Builder
	private Product(String name, int price, String description, String imageUrl) {
		validatePrice(price);
		this.name = name;
		this.price = price;
		this.description = description;
		this.imageUrl = imageUrl;
		this.isDeleted = false;
	}

	public void update(String name, int price, String description, String imageUrl) {
		validateNotDeleted();
		validatePrice(price);
		this.name = name;
		this.price = price;
		this.description = description;
		this.imageUrl = imageUrl;
	}

	public void delete() {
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

	private static void validatePrice(int price) {
		if (price <= 0) {
			throw new BusinessException(ErrorCode.INVALID_PRICE);
		}
	}
}
