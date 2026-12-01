package com.gridsandcircles.product.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.gridsandcircles.global.config.JpaAuditingConfig;
import com.gridsandcircles.product.entity.Product;

@DataJpaTest
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class ProductRepositoryTest {

	@Autowired
	private ProductRepository productRepository;

	private Product saveProduct(String name) {
		return productRepository.save(Product.builder().name(name).price(5000).build());
	}

	@Test
	@DisplayName("상품을 저장하면 id와 생성·수정 시각이 기록된다")
	void save() {
		Product saved = saveProduct("Columbia Nariño");

		assertThat(saved.getId()).isNotNull();
		assertThat(saved.getCreatedAt()).isNotNull();
		assertThat(saved.getUpdatedAt()).isNotNull();
	}

	@Test
	@DisplayName("고객용 목록은 삭제된 상품을 제외하고 id 오름차순으로 반환하며, 전체 목록은 삭제된 상품도 포함한다")
	void findAllByIsDeletedFalseOrderByIdAsc() {
		Product first = saveProduct("Columbia Nariño");
		Product deleted = saveProduct("Brazil Serra");
		Product third = saveProduct("Ethiopia Sidamo");
		deleted.delete();
		productRepository.flush();

		List<Product> customerProducts = productRepository.findAllByIsDeletedFalseOrderByIdAsc();
		List<Product> allProducts = productRepository.findAll();

		assertThat(customerProducts).extracting(Product::getId).containsExactly(first.getId(), third.getId());
		assertThat(allProducts).extracting(Product::getId)
			.containsExactlyInAnyOrder(first.getId(), deleted.getId(), third.getId());
	}

	@Test
	@DisplayName("관리자용 목록은 삭제된 상품을 포함해 id 오름차순으로 반환한다")
	void findAllByOrderByIdAsc() {
		Product first = saveProduct("Columbia Nariño");
		Product deleted = saveProduct("Brazil Serra");
		Product third = saveProduct("Ethiopia Sidamo");
		deleted.delete();
		productRepository.flush();

		List<Product> products = productRepository.findAllByOrderByIdAsc();

		assertThat(products).extracting(Product::getId)
			.containsExactly(first.getId(), deleted.getId(), third.getId());
		assertThat(products).extracting(Product::isDeleted).containsExactly(false, true, false);
	}

	@Test
	@DisplayName("관리자용 목록을 삭제 여부로 거르면 해당 상품만 id 오름차순으로 반환한다")
	void findAllByIsDeletedOrderByIdAsc() {
		Product first = saveProduct("Columbia Nariño");
		Product deleted = saveProduct("Brazil Serra");
		Product third = saveProduct("Ethiopia Sidamo");
		deleted.delete();
		productRepository.flush();

		assertThat(productRepository.findAllByIsDeletedOrderByIdAsc(true)).extracting(Product::getId)
			.containsExactly(deleted.getId());
		assertThat(productRepository.findAllByIsDeletedOrderByIdAsc(false)).extracting(Product::getId)
			.containsExactly(first.getId(), third.getId());
	}

	@Test
	@DisplayName("삭제된 상품은 고객용 단건 조회에서 조회되지 않는다")
	void findByIdAndIsDeletedFalse() {
		Product active = saveProduct("Columbia Nariño");
		Product deleted = saveProduct("Brazil Serra");
		deleted.delete();
		productRepository.flush();

		assertThat(productRepository.findByIdAndIsDeletedFalse(active.getId())).isPresent();
		assertThat(productRepository.findByIdAndIsDeletedFalse(deleted.getId())).isEmpty();
		assertThat(productRepository.findById(deleted.getId())).isPresent();
	}
}
