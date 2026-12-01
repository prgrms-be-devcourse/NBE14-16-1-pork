package com.gridsandcircles.product.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.product.dto.AdminProductResponse;
import com.gridsandcircles.product.dto.ProductCreateRequest;
import com.gridsandcircles.product.dto.ProductResponse;
import com.gridsandcircles.product.dto.ProductUpdateRequest;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

	private final ProductRepository productRepository;

	public List<ProductResponse> getProducts() {
		return productRepository.findAllByIsDeletedFalseOrderByIdAsc().stream()
			.map(ProductResponse::from)
			.toList();
	}

	/**
	 * 고객용 상품 상세. 없거나 삭제된 상품이면 PRODUCT_NOT_FOUND(40401).
	 */
	public ProductResponse getProduct(Integer productId) {
		Product product = productRepository.findByIdAndIsDeletedFalse(productId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
		return ProductResponse.from(product);
	}

	/**
	 * 관리자용 상품 목록을 등록 순(id 오름차순)으로 반환한다.
	 * isDeleted가 null이면 삭제된 상품을 포함한 전체, true면 삭제된 상품만, false면 판매 중인 상품만 반환한다.
	 */
	public List<AdminProductResponse> getAdminProducts(Boolean isDeleted) {
		List<Product> products = (isDeleted == null)
			? productRepository.findAllByOrderByIdAsc()
			: productRepository.findAllByIsDeletedOrderByIdAsc(isDeleted);
		return products.stream()
			.map(AdminProductResponse::from)
			.toList();
	}

	@Transactional
	public ProductResponse createProduct(ProductCreateRequest request) {
		Product product = productRepository.save(request.toEntity());
		return ProductResponse.from(product);
	}

	/**
	 * 삭제된 상품이면 40401이 아니라 PRODUCT_DELETED(40901)가 나가야 하므로 findById로 조회한다.
	 */
	@Transactional
	public ProductResponse updateProduct(Integer productId, ProductUpdateRequest request) {
		Product product = productRepository.findById(productId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
		product.update(request.name(), request.price(), request.description(), request.imageUrl());
		return ProductResponse.from(product);
	}

	/**
	 * 소프트 삭제. 삭제된 상품도 조회해야 엔티티가 "이미 삭제됨"을 판단하므로 findById를 쓴다.
	 * 없는 상품과 이미 삭제된 상품 모두 PRODUCT_NOT_FOUND(40401).
	 */
	@Transactional
	public void deleteProduct(Integer productId) {
		Product product = productRepository.findById(productId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
		product.delete();
	}
}
