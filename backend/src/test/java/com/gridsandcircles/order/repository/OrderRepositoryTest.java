package com.gridsandcircles.order.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.gridsandcircles.global.config.JpaAuditingConfig;
import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderItem;
import com.gridsandcircles.order.entity.OrderLine;
import com.gridsandcircles.order.entity.OrderStatus;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;

@DataJpaTest
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class OrderRepositoryTest {

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private TestEntityManager entityManager;

	private Product saveProduct(String name, int price) {
		return productRepository.save(Product.builder().name(name).price(price).build());
	}

	private Order createOrder(List<OrderLine> orderLines) {
		return Order.create("customer@example.com", "서울시 강남구 테헤란로 1", "06236", orderLines);
	}

	@Test
	@DisplayName("주문을 저장하면 주문 상품도 함께 저장되고, 다시 조회할 수 있다")
	void saveWithItems() {
		Product columbia = saveProduct("Columbia Nariño", 5000);
		Product brazil = saveProduct("Brazil Serra", 7000);
		Order order = createOrder(List.of(new OrderLine(columbia, 2), new OrderLine(brazil, 1)));

		Order saved = orderRepository.save(order);
		entityManager.flush();
		entityManager.clear();

		Order found = orderRepository.findById(saved.getId()).orElseThrow();
		assertThat(found.getEmail()).isEqualTo("customer@example.com");
		assertThat(found.getStatus()).isEqualTo(OrderStatus.PENDING);
		assertThat(found.getTotalPrice()).isEqualTo(17000);
		assertThat(found.getCreatedAt()).isNotNull();
		assertThat(found.getOrderItems())
			.extracting(OrderItem::getId)
			.doesNotContainNull();
		assertThat(found.getOrderItems())
			.extracting(item -> item.getProduct().getId(), OrderItem::getQuantity, OrderItem::getUnitPrice)
			.containsExactlyInAnyOrder(
				tuple(columbia.getId(), 2, 5000),
				tuple(brazil.getId(), 1, 7000));
	}

	@Test
	@DisplayName("상품이 소프트 삭제되어도 기존 주문은 상품을 계속 참조한다")
	void keepProductReferenceAfterSoftDelete() {
		Product product = saveProduct("Columbia Nariño", 5000);
		Order saved = orderRepository.save(createOrder(List.of(new OrderLine(product, 1))));

		product.delete();
		entityManager.flush();
		entityManager.clear();

		Order found = orderRepository.findById(saved.getId()).orElseThrow();
		Product orderedProduct = found.getOrderItems().get(0).getProduct();
		assertThat(orderedProduct.getName()).isEqualTo("Columbia Nariño");
		assertThat(orderedProduct.isDeleted()).isTrue();
	}
}
