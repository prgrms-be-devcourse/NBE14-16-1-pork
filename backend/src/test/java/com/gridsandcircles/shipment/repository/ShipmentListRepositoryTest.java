package com.gridsandcircles.shipment.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAccessor;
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
import com.gridsandcircles.shipment.entity.Shipment;

@DataJpaTest
@ActiveProfiles("test")
@Import(ShipmentListRepositoryTest.AuditingConfig.class)
class ShipmentListRepositoryTest {

	private static final LocalDate CUTOFF_DATE = LocalDate.of(2026, 11, 30);
	private static final LocalDateTime CUTOFF_TIME = CUTOFF_DATE.atTime(14, 0);
	private static final String EMAIL = "customer@example.com";
	private static final String ADDRESS = "서울특별시 강남구 테헤란로 123";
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
	@DisplayName("마감일 미지정 시 전체 배송을 마감일과 ID 내림차순으로 조회한다")
	void findAllShipments() {
		Shipment first = saveShipment(EMAIL, CUTOFF_DATE);
		Shipment second = saveShipment("second@example.com", CUTOFF_DATE);
		Shipment older = saveShipment(EMAIL, CUTOFF_DATE.minusDays(1));

		entityManager.clear();

		assertThat(shipmentRepository.findShipmentList(null))
			.extracting(ShipmentListProjection::getShipmentId)
			.containsExactly(second.getId(), first.getId(), older.getId());
	}

	@Test
	@DisplayName("마감일 지정 시 해당 날짜의 배송만 조회한다")
	void findShipmentsByCutoffDate() {
		Shipment first = saveShipment(EMAIL, CUTOFF_DATE);
		Shipment second = saveShipment("second@example.com", CUTOFF_DATE);
		saveShipment(EMAIL, CUTOFF_DATE.minusDays(1));

		entityManager.clear();

		assertThat(shipmentRepository.findShipmentList(CUTOFF_DATE))
			.extracting(ShipmentListProjection::getShipmentId)
			.containsExactly(second.getId(), first.getId());
	}

	@Test
	@DisplayName("배송에 연결된 주문만 집계하고 상품 종류와 수량은 주문 개수에 포함하지 않는다")
	void countLinkedOrders() {
		Shipment shipment = saveShipment(EMAIL, CUTOFF_DATE);
		Shipment emptyShipment = saveShipment("other@example.com", CUTOFF_DATE);

		Product columbia = saveProduct("Columbia Narino");
		Product brazil = saveProduct("Brazil Serra");

		Order first = saveOrder(List.of(
			new OrderLine(columbia, 2),
			new OrderLine(brazil, 3)));

		Order second = saveOrder(List.of(new OrderLine(columbia, 4)));

		// 배송에 연결하지 않은 같은 고객의 주문은 집계 대상이 아니다.
		saveOrder(List.of(new OrderLine(columbia, 1)));

		first.confirmShipment(shipment, CUTOFF_TIME);
		second.confirmShipment(shipment, CUTOFF_TIME);

		entityManager.flush();
		entityManager.clear();

		List<ShipmentListProjection> result =
			shipmentRepository.findShipmentList(CUTOFF_DATE);

		assertThat(result)
			.extracting(ShipmentListProjection::getShipmentId,
				ShipmentListProjection::getOrderCount)
			.containsExactly(
				tuple(emptyShipment.getId(), 0L),
				tuple(shipment.getId(), 2L));

		ShipmentListProjection found = result.get(1);

		assertThat(found.getEmail()).isEqualTo(EMAIL);
		assertThat(found.getAddress()).isEqualTo(ADDRESS);
		assertThat(found.getPostcode()).isEqualTo(POSTCODE);
		assertThat(found.getCutoffDate()).isEqualTo(CUTOFF_DATE);
	}

	@Test
	@DisplayName("조회할 배송이 없으면 빈 목록을 반환한다")
	void findEmptyShipments() {
		assertThat(shipmentRepository.findShipmentList(null)).isEmpty();
	}

	@Test
	@DisplayName("지정된 마감일에 해당하는 배송이 없으면 빈 목록을 반환한다")
	void findEmptyShipmentsByCutoffDate() {
		saveShipment(EMAIL, CUTOFF_DATE);

		assertThat(shipmentRepository.findShipmentList(CUTOFF_DATE.plusDays(1)))
			.isEmpty();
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

	private Product saveProduct(String name) {
		return productRepository.saveAndFlush(
			Product.builder()
				.name(name)
				.price(5000)
				.build());
	}

	private Order saveOrder(List<OrderLine> orderLines) {
		return orderRepository.saveAndFlush(
			Order.create(EMAIL, ADDRESS, POSTCODE, orderLines));
	}

	@TestConfiguration(proxyBeanMethods = false)
	@EnableJpaAuditing(dateTimeProviderRef = "shipmentListTestDateTimeProvider")
	static class AuditingConfig {

		@Bean
		DateTimeProvider shipmentListTestDateTimeProvider() {
			return () -> Optional.<TemporalAccessor>of(CUTOFF_TIME.minusMinutes(1));
		}
	}
}
