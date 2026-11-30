package com.gridsandcircles.product.dto;

import com.gridsandcircles.product.entity.Product;

import jakarta.validation.constraints.NotNull;

/**
 * 상품명·길이·가격 범위 검증은 수정 API와 같은 메시지를 쓰도록 엔티티에서 처리한다.
 * 여기서는 int 변환 시 NPE가 나지 않도록 가격 누락만 막는다.
 */
public record ProductCreateRequest(
	String name,
	@NotNull(message = "상품 가격을 입력해 주세요.")
	Integer price,
	String description,
	String imageUrl
) {

	public Product toEntity() {
		return Product.builder()
			.name(name)
			.price(price)
			.description(description)
			.imageUrl(imageUrl)
			.build();
	}
}
