package com.gridsandcircles.product.dto;

import jakarta.validation.constraints.NotNull;

/**
 * PUT 전체 교체 요청. description, imageUrl을 생략하거나 null로 보내면 값이 지워진다.
 * 상품명·길이·가격 범위 검증은 등록과 같은 메시지를 쓰도록 엔티티에서 처리하고,
 * 여기서는 int 변환 시 NPE가 나지 않도록 가격 누락만 막는다.
 */
public record ProductUpdateRequest(
	String name,
	@NotNull(message = "상품 가격을 입력해 주세요.")
	Integer price,
	String description,
	String imageUrl
) {
}
