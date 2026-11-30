package com.gridsandcircles.product.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gridsandcircles.product.entity.Product;

/**
 * 관리자 조회는 삭제된 상품을 포함하므로 findAllByOrderByIdAsc·findById를, 고객 조회는 IsDeletedFalse 메서드를 사용한다.
 */
public interface ProductRepository extends JpaRepository<Product, Integer> {

	List<Product> findAllByIsDeletedFalseOrderByIdAsc();

	List<Product> findAllByOrderByIdAsc();

	List<Product> findAllByIsDeletedOrderByIdAsc(boolean isDeleted);

	Optional<Product> findByIdAndIsDeletedFalse(Integer id);
}
