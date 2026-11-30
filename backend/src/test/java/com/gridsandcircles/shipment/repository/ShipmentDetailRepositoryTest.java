package com.gridsandcircles.shipment.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import com.gridsandcircles.order.entity.Order;
import com.gridsandcircles.order.entity.OrderLine;
import com.gridsandcircles.order.repository.OrderRepository;
import com.gridsandcircles.product.entity.Product;
import com.gridsandcircles.product.repository.ProductRepository;
import com.gridsandcircles.shipment.dto.ShipmentItemResponse;
import com.gridsandcircles.shipment.dto.ShipmentOrderResponse;
import com.gridsandcircles.shipment.entity.Shipment;

@DataJpaTest
@Import(ShipmentDetailRepositoryTest.AuditingConfig.class)
@ActiveProfiles("test")
class ShipmentDetailRepositoryTest {

	private static final LocalDate CUTOFF_DATE =
		LocalDate.of(2026, 11, 30);

	private static final String EMAIL = "customer@example.com";
	private static final String OTHER_EMAIL = "other@example.com";
	private static final String ADDRESS = "서울시 강남구";
	private static final String POSTCODE = "06133";
	private static final String PRODUCT_NAME = "테스트 원두";

	@Autowired
	private ShipmentRepository shipmentRepository;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	@DisplayName("연결된 주문 금액과 상품 ID별 수량 합계를 반환한다")
	void findShipmentDetails() {
		Shipment shipment = saveShipment(EMAIL);
		Shipment otherShipment = saveShipment(OTHER_EMAIL);

		Product firstProduct = saveProduct(5000);
		Product secondProduct = saveProduct(6000);

		Order first = saveOrder(EMAIL, List.of(
			new OrderLine(firstProduct, 2),
			new OrderLine(secondProduct, 1)));

		firstProduct.update(PRODUCT_NAME, 7000, null, null);

		Order second = saveOrder(EMAIL, List.of(
			new OrderLine(firstProduct, 3)));

		first.confirmShipment(shipment, CUTOFF_DATE.atTime(14, 0));
		second.confirmShipment(shipment, CUTOFF_DATE.atTime(14, 0));

		// 배송에 연결되지 않은 주문은 제외한다.
		saveOrder(EMAIL, List.of(new OrderLine(firstProduct, 4)));

		// 다른 배송에 연결된 주문도 제외한다.
		Order other = saveOrder(OTHER_EMAIL, List.of(
			new OrderLine(firstProduct, 8)));

		other.confirmShipment(
			otherShipment, CUTOFF_DATE.atTime(14, 0));

		// 논리 삭제된 상품의 기존 주문 정보는 유지한다.
		firstProduct.delete();

		entityManager.flush();
		entityManager.clear();

		List<ShipmentOrderResponse> orders =
			shipmentRepository.findShipmentOrders(shipment.getId());

		List<ShipmentItemResponse> items =
			shipmentRepository.findShipmentItems(shipment.getId());

		assertThat(orders).containsExactly(
			new ShipmentOrderResponse(first.getId(), 16000),
			new ShipmentOrderResponse(second.getId(), 21000));

		assertThat(items).containsExactly(
			new ShipmentItemResponse(
				firstProduct.getId(), PRODUCT_NAME, 5L),
			new ShipmentItemResponse(
				secondProduct.getId(), PRODUCT_NAME, 1L));
	}

	@Test
	@DisplayName("연결된 주문이 없는 배송은 빈 주문 및 상품 목록을 반환한다")
	void findEmptyShipmentDetails() {
		Shipment shipment = saveShipment(EMAIL);

		entityManager.clear();

		assertThat(shipmentRepository.findShipmentOrders(
			shipment.getId())).isEmpty();

		assertThat(shipmentRepository.findShipmentItems(
			shipment.getId())).isEmpty();
	}

	private Product saveProduct(int price) {
		return productRepository.saveAndFlush(
			Product.builder()
				.name(PRODUCT_NAME)
				.price(price)
				.build());
	}

	private Shipment saveShipment(String email) {
		return shipmentRepository.saveAndFlush(
			Shipment.builder()
				.email(email)
				.address(ADDRESS)
				.postcode(POSTCODE)
				.cutoffDate(CUTOFF_DATE)
				.build());
	}

	private Order saveOrder(String email, List<OrderLine> orderLines) {
		return orderRepository.saveAndFlush(
			Order.create(
				email,
				ADDRESS,
				POSTCODE,
				orderLines));
	}

	@TestConfiguration(proxyBeanMethods = false)
	@EnableJpaAuditing(dateTimeProviderRef = "shipmentDetailTestDateTimeProvider")
	static class AuditingConfig {

		@Bean
		DateTimeProvider shipmentDetailTestDateTimeProvider() {
			return () -> Optional.of(CUTOFF_DATE.atTime(13, 0));
		}
	}
}
