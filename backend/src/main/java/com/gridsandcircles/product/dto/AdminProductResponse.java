package com.gridsandcircles.product.dto;

import java.time.LocalDateTime;

import com.gridsandcircles.product.entity.Product;

/**
 * 관리자 상품 목록용 응답. 삭제 여부와 생성·수정 시각을 포함한다.
 * 시각 형식은 DTO에서 맞추지 않고 전역 Jackson 설정(PORK-31)을 따른다.
 */
public record AdminProductResponse(
	Integer productId,
	String name,
	int price,
	String description,
	String imageUrl,
	boolean isDeleted,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {

	public static AdminProductResponse from(Product product) {
		return new AdminProductResponse(
			product.getId(),
			product.getName(),
			product.getPrice(),
			product.getDescription(),
			product.getImageUrl(),
			product.isDeleted(),
			product.getCreatedAt(),
			product.getUpdatedAt()
		);
	}
}
