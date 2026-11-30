package com.gridsandcircles.product.dto;

import com.gridsandcircles.product.entity.Product;

/**
 * 삭제 여부·생성 시각 등 내부 관리용 값은 포함하지 않는다.
 */
public record ProductResponse(
	Integer productId,
	String name,
	int price,
	String description,
	String imageUrl
) {

	public static ProductResponse from(Product product) {
		return new ProductResponse(
			product.getId(),
			product.getName(),
			product.getPrice(),
			product.getDescription(),
			product.getImageUrl()
		);
	}
}
