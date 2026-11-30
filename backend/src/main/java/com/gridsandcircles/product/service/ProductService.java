package com.gridsandcircles.product.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;
import com.gridsandcircles.product.dto.ProductCreateRequest;
import com.gridsandcircles.product.dto.ProductResponse;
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

	@Transactional
	public ProductResponse createProduct(ProductCreateRequest request) {
		Product product = productRepository.save(request.toEntity());
		return ProductResponse.from(product);
	}
}
