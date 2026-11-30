package com.gridsandcircles.shipment.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.springframework.dao.DataIntegrityViolationException;

import com.gridsandcircles.global.config.JpaAuditingConfig;
import com.gridsandcircles.shipment.entity.Shipment;

import jakarta.persistence.EntityManager;

@DataJpaTest
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class ShipmentRepositoryTest {

	@Autowired
	private ShipmentRepository shipmentRepository;

	@Autowired
	private EntityManager entityManager;

	private Shipment saveShipment(String email, LocalDate cutoffDate) {
		return shipmentRepository.saveAndFlush(Shipment.builder()
			.email(email)
			.address("서울특별시 강남구")
			.postcode("06133")
			.cutoffDate(cutoffDate)
			.build());
	}

	@Test
	@DisplayName("배송을 저장하면 ID와 생성 및 수정 시각이 기록된다")
	void save() {
		LocalDate cutoffDate = LocalDate.of(2026, 11, 30);
		Shipment saved = saveShipment("customer@example.com", cutoffDate);

		entityManager.clear();

		Shipment found = shipmentRepository.findById(saved.getId())
			.orElseThrow();

		assertThat(found.getId()).isNotNull();
		assertThat(found.getEmail()).isEqualTo("customer@example.com");
		assertThat(found.getAddress()).isEqualTo("서울특별시 강남구");
		assertThat(found.getPostcode()).isEqualTo("06133");
		assertThat(found.getCutoffDate()).isEqualTo(cutoffDate);
		assertThat(found.getCreatedAt()).isNotNull();
		assertThat(found.getUpdatedAt()).isNotNull();
	}

	@Test
	@DisplayName("특정 주문 마감일에 해당하는 배송만 조회한다")
	void findAllByCutoffDate() {
		LocalDate cutoffDate = LocalDate.of(2026, 11, 30);

		Shipment first = saveShipment("first@example.com", cutoffDate);
		Shipment second = saveShipment("second@example.com", cutoffDate);
		saveShipment("third@example.com", cutoffDate.plusDays(1));

		entityManager.clear();

		List<Shipment> shipments =
			shipmentRepository.findAllByCutoffDate(cutoffDate);

		assertThat(shipments)
			.extracting(Shipment::getId)
			.containsExactlyInAnyOrder(first.getId(), second.getId());
	}

	@Test
	@DisplayName("해당 주문 마감일의 배송이 없으면 빈 목록을 반환한다")
	void findAllByCutoffDateEmpty() {
		LocalDate cutoffDate = LocalDate.of(2026, 11, 30);

		saveShipment("customer@example.com", cutoffDate);

		List<Shipment> shipments =
			shipmentRepository.findAllByCutoffDate(cutoffDate.plusDays(1));

		assertThat(shipments).isEmpty();
	}

	@Test
	@DisplayName("동일한 배송 그룹은 중복 저장할 수 없다")
	void saveDuplicateShipment() {
		LocalDate cutoffDate = LocalDate.of(2026, 11, 30);

		saveShipment("customer@example.com", cutoffDate);

		assertThatThrownBy(() ->
			saveShipment("customer@example.com", cutoffDate))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@DisplayName("동일 고객이라도 배송지가 다르면 별도로 저장할 수 있다")
	void saveDifferentAddress() {
		LocalDate cutoffDate = LocalDate.of(2026, 11, 30);

		Shipment first = saveShipment("customer@example.com", cutoffDate);

		Shipment second = shipmentRepository.saveAndFlush(Shipment.builder()
			.email("customer@example.com")
			.address("서울특별시 서초구")
			.postcode("06133")
			.cutoffDate(cutoffDate)
			.build());

		assertThat(second.getId()).isNotEqualTo(first.getId());
	}

	@Test
	@DisplayName("이메일, 마감일, 주소, 우편번호가 모두 일치하는 배송을 조회한다")
	void findByShipmentGroup() {
		LocalDate cutoffDate = LocalDate.of(2026, 11, 30);

		Shipment saved = saveShipment(
			"customer@example.com", cutoffDate);

		entityManager.clear();

		assertThat(shipmentRepository
			.findByEmailAndCutoffDateAndAddressAndPostcode(
				"customer@example.com",
				cutoffDate,
				"서울특별시 강남구",
				"06133"))
			.isPresent()
			.get()
			.extracting(Shipment::getId)
			.isEqualTo(saved.getId());
	}

	@Test
	@DisplayName("배송 그룹의 조건이 하나라도 다르면 기존 배송을 조회하지 않는다")
	void findByDifferentShipmentGroup() {
		LocalDate cutoffDate = LocalDate.of(2026, 11, 30);

		saveShipment("customer@example.com", cutoffDate);

		entityManager.clear();

		assertThat(shipmentRepository
			.findByEmailAndCutoffDateAndAddressAndPostcode(
				"other@example.com",
				cutoffDate,
				"서울특별시 강남구",
				"06133"))
			.isEmpty();

		assertThat(shipmentRepository
			.findByEmailAndCutoffDateAndAddressAndPostcode(
				"customer@example.com",
				cutoffDate.plusDays(1),
				"서울특별시 강남구",
				"06133"))
			.isEmpty();

		assertThat(shipmentRepository
			.findByEmailAndCutoffDateAndAddressAndPostcode(
				"customer@example.com",
				cutoffDate,
				"서울특별시 서초구",
				"06133"))
			.isEmpty();

		assertThat(shipmentRepository
			.findByEmailAndCutoffDateAndAddressAndPostcode(
				"customer@example.com",
				cutoffDate,
				"서울특별시 강남구",
				"06500"))
			.isEmpty();
	}
}
