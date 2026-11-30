package com.gridsandcircles.product.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gridsandcircles.global.response.ApiResponse;
import com.gridsandcircles.product.dto.ProductResponse;
import com.gridsandcircles.product.service.ProductService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "상품", description = "고객용 상품 조회 API")
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

	private final ProductService productService;

	@Operation(summary = "상품 목록 조회", description = "삭제되지 않은 상품을 등록 순으로 조회한다.")
	@GetMapping
	public ResponseEntity<ApiResponse<List<ProductResponse>>> getProducts() {
		return ResponseEntity.ok(ApiResponse.ok(productService.getProducts()));
	}

	@Operation(summary = "상품 상세 조회", description = "없거나 삭제된 상품이면 40401을 반환한다.")
	@GetMapping("/{productId}")
	public ResponseEntity<ApiResponse<ProductResponse>> getProduct(@PathVariable Integer productId) {
		return ResponseEntity.ok(ApiResponse.ok(productService.getProduct(productId)));
	}
}
