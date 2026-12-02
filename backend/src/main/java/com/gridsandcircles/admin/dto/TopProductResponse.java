package com.gridsandcircles.admin.dto;

public record TopProductResponse(
	Integer productId,
	String productName,
	long totalQuantity
) {
}
