package com.gridsandcircles.product.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gridsandcircles.global.response.ApiResponse;
import com.gridsandcircles.product.dto.AdminProductResponse;
import com.gridsandcircles.product.dto.ProductCreateRequest;
import com.gridsandcircles.product.dto.ProductResponse;
import com.gridsandcircles.product.dto.ProductUpdateRequest;
import com.gridsandcircles.product.service.ProductService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "관리자 상품", description = "관리자용 상품 관리 API")
@RestController
@RequestMapping("/api/v1/admin/products")
@RequiredArgsConstructor
public class AdminProductController {

	private final ProductService productService;

	@Operation(summary = "관리자 상품 목록 조회",
		description = "상품을 등록 순으로 조회한다. isDeleted를 생략하면 삭제된 상품을 포함한 전체, "
			+ "true면 삭제된 상품만, false면 판매 중인 상품만 반환한다. 잘못된 값이면 40001을 반환한다.")
	@GetMapping
	public ResponseEntity<ApiResponse<List<AdminProductResponse>>> getProducts(
		@Parameter(description = "삭제 여부 필터 (생략 시 전체)")
		@RequestParam(required = false) Boolean isDeleted
	) {
		return ResponseEntity.ok(ApiResponse.ok(productService.getAdminProducts(isDeleted)));
	}

	@Operation(summary = "상품 등록", description = "상품을 등록하고 생성된 상품을 반환한다.")
	@PostMapping
	public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
		@Valid @RequestBody ProductCreateRequest request
	) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(ApiResponse.ok(productService.createProduct(request)));
	}

	@Operation(summary = "상품 수정", description = "상품 정보를 전체 교체한다. 삭제된 상품이면 40901을 반환한다.")
	@PutMapping("/{productId}")
	public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
		@PathVariable Integer productId,
		@Valid @RequestBody ProductUpdateRequest request
	) {
		return ResponseEntity.ok(ApiResponse.ok(productService.updateProduct(productId, request)));
	}

	@Operation(summary = "상품 삭제", description = "상품을 소프트 삭제한다. 없거나 이미 삭제된 상품이면 40401을 반환한다.")
	@DeleteMapping("/{productId}")
	public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable Integer productId) {
		productService.deleteProduct(productId);
		return ResponseEntity.ok(ApiResponse.ok());
	}
}
