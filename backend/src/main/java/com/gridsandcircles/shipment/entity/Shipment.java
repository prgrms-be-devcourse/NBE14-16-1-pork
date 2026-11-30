package com.gridsandcircles.shipment.entity;

import java.time.LocalDate;

import com.gridsandcircles.global.entity.BaseTimeEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 동일 고객의 같은 집계 기간 및 배송지 주문을
 * 하나의 배송 단위로 관리하는 엔티티.
 */
@Getter
@Entity
@Table(name = "shipments")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Shipment extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "shipment_id")
	private Integer id;

	@Column(nullable = false, length = 255)
	private String email;

	@Column(nullable = false, length = 255)
	private String address;

	@Column(nullable = false, length = 30)
	private String postcode;

	@Column(name = "cutoff_date", nullable = false)
	private LocalDate cutoffDate;

	@Builder
	private Shipment(String email, String address, String postcode, LocalDate cutoffDate) {
		this.email = email;
		this.address = address;
		this.postcode = postcode;
		this.cutoffDate = cutoffDate;
	}
}
