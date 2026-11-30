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
import com.gridsandcircles.shipment.dto.ShipmentListResponse;
import com.gridsandcircles.shipment.entity.Shipment;

@DataJpaTest
@Import(ShipmentListRepositoryTest.AuditingConfig.class)
@ActiveProfiles("test")
class ShipmentListRepositoryTest {

	private static final LocalDate CUTOFF_DATE =
		LocalDate.of(2026, 11, 30);

	private static final String EMAIL = "customer@example.com";
	private static final String ADDRESS = "서울시 강남구";
	private static final String POSTCODE = "06133";

	@Autowired
	private ShipmentRepository shipmentRepository;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	@DisplayName("배송별 연결된 주문 개수를 조회한다")
	void findShipmentListWithOrderCount() {
		Shipment shipment = saveShipment(EMAIL, CUTOFF_DATE);

		Product product = productRepository.saveAndFlush(
			Product.builder()
				.name("Columbia Narino")
				.price(5000)
				.build());

		Order first = saveOrder(product);
		Order second = saveOrder(product);

		// 아직 배송에 연결되지 않은 주문은 집계하지 않는다.
		saveOrder(product);

		first.confirmShipment(
			shipment, CUTOFF_DATE.atTime(14, 0));

		second.confirmShipment(
			shipment, CUTOFF_DATE.atTime(14, 0));

		entityManager.flush();
		entityManager.clear();

		List<ShipmentListResponse> result =
			shipmentRepository.findShipmentList(null);

		assertThat(result).containsExactly(
			new ShipmentListResponse(
				shipment.getId(),
				EMAIL,
				ADDRESS,
				POSTCODE,
				CUTOFF_DATE,
				2L));
	}

	@Test
	@DisplayName("집계일 조건으로 배송 목록을 조회한다")
	void findShipmentListByCutoffDate() {
		Shipment first = saveShipment(
			"first@example.com", CUTOFF_DATE);

		saveShipment(
			"second@example.com", CUTOFF_DATE.plusDays(1));

		entityManager.clear();

		List<ShipmentListResponse> result =
			shipmentRepository.findShipmentList(CUTOFF_DATE);

		assertThat(result)
			.extracting(ShipmentListResponse::shipmentId)
			.containsExactly(first.getId());
	}

	@Test
	@DisplayName("전체 배송을 마감일 내림차순과 ID 오름차순으로 조회한다")
	void findAllShipmentsInOrder() {
		Shipment first = saveShipment(
			"first@example.com", CUTOFF_DATE);

		Shipment second = saveShipment(
			"second@example.com", CUTOFF_DATE.plusDays(1));

		Shipment third = saveShipment(
			"third@example.com", CUTOFF_DATE.plusDays(1));

		entityManager.clear();

		assertThat(shipmentRepository.findShipmentList(null))
			.extracting(ShipmentListResponse::shipmentId)
			.containsExactly(
				second.getId(), third.getId(), first.getId());
	}

	@Test
	@DisplayName("연결된 주문이 없는 배송은 주문 개수가 0이다")
	void findShipmentWithoutOrders() {
		saveShipment(EMAIL, CUTOFF_DATE);

		entityManager.clear();

		assertThat(shipmentRepository.findShipmentList(null))
			.extracting(ShipmentListResponse::orderCount)
			.containsExactly(0L);
	}

	@Test
	@DisplayName("조회 조건과 일치하는 배송이 없으면 빈 목록을 반환한다")
	void findEmptyShipmentList() {
		saveShipment(EMAIL, CUTOFF_DATE);

		assertThat(shipmentRepository.findShipmentList(
			CUTOFF_DATE.plusDays(1))).isEmpty();
	}

	private Shipment saveShipment(String email, LocalDate cutoffDate) {
		return shipmentRepository.saveAndFlush(
			Shipment.builder()
				.email(email)
				.address(ADDRESS)
				.postcode(POSTCODE)
				.cutoffDate(cutoffDate)
				.build());
	}

	private Order saveOrder(Product product) {
		return orderRepository.saveAndFlush(
			Order.create(
				EMAIL,
				ADDRESS,
				POSTCODE,
				List.of(new OrderLine(product, 1))));
	}

	@TestConfiguration(proxyBeanMethods = false)
	@EnableJpaAuditing(dateTimeProviderRef = "shipmentListTestDateTimeProvider")
	static class AuditingConfig {

		@Bean
		DateTimeProvider shipmentListTestDateTimeProvider() {
			return () -> Optional.of(
				CUTOFF_DATE.atTime(13, 0));
		}
	}
}
