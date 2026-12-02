package com.gridsandcircles.order.dto;

import java.util.List;

import com.gridsandcircles.order.dto.OrderCreateRequest.Item;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record OrderUpdateRequest(
	String address,
	String postcode,
	@NotNull @Valid List<@NotNull Item> items
) {
}
