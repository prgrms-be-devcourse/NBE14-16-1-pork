package com.gridsandcircles.order.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record OrderCreateRequest(
	String email,
	String address,
	String postcode,
	@NotNull @Valid List<@NotNull Item> items
) {

	public record Item(
		@NotNull Integer productId,
		@NotNull Integer quantity
	) {
	}
}
