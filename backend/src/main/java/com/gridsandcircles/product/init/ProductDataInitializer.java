package com.gridsandcircles.product.init;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 로컬 개발용 샘플 상품 데이터.
 * 상품 테이블이 비어 있을 때만 넣으므로 서버를 재시작해도 중복되지 않는다. 테스트(test 프로파일)에서는 실행하지 않는다.
 */
@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class ProductDataInitializer implements ApplicationRunner {

	private final ProductRepository productRepository;

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (productRepository.count() > 0) {
			return;
		}

		List<Product> products = List.of(
			createProduct("Columbia Nariño", 5000, "산뜻한 산미와 부드러운 단맛의 콜롬비아 나리뇨 원두"),
			createProduct("Brazil Serra Do Caparaó", 6000, "견과류의 고소함과 초콜릿 향이 어우러진 브라질 원두"),
			createProduct("Columbia Quindío", 5500, "균형 잡힌 바디감과 은은한 과일 향의 콜롬비아 킨디오 원두"),
			createProduct("Ethiopia Sidamo", 7000, "꽃 향기와 밝은 산미가 돋보이는 에티오피아 시다모 원두")
		);
		productRepository.saveAll(products);
		log.info("샘플 상품 {}개를 등록했습니다.", products.size());
	}

	private Product createProduct(String name, int price, String description) {
		return Product.builder()
			.name(name)
			.price(price)
			.description(description)
			.build();
	}
}
