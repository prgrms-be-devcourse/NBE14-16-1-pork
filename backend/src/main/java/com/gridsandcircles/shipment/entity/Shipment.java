package com.gridsandcircles.shipment.entity;

import java.time.LocalDate;

import com.gridsandcircles.global.entity.BaseTimeEntity;
import com.gridsandcircles.global.exception.BusinessException;
import com.gridsandcircles.global.exception.ErrorCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
@Table(name = "shipments", uniqueConstraints = @UniqueConstraint(
	name = "uk_shipments_group",
	columnNames = {"email", "cutoff_date", "address", "postcode"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Shipment extends BaseTimeEntity {

	private static final int MAX_EMAIL_LENGTH = 255;
	private static final int MAX_ADDRESS_LENGTH = 255;
	private static final int MAX_POSTCODE_LENGTH = 30;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "shipment_id")
	private Integer id;

	@Column(nullable = false, length = MAX_EMAIL_LENGTH)
	private String email;

	@Column(nullable = false, length = MAX_ADDRESS_LENGTH)
	private String address;

	@Column(nullable = false, length = MAX_POSTCODE_LENGTH)
	private String postcode;

	@Column(name = "cutoff_date", nullable = false)
	private LocalDate cutoffDate;

	@Builder
	private Shipment(String email, String address, String postcode, LocalDate cutoffDate) {
		validate(email, address, postcode, cutoffDate);
		this.email = email;
		this.address = address;
		this.postcode = postcode;
		this.cutoffDate = cutoffDate;
	}

	private static void validate(String email, String address, String postcode, LocalDate cutoffDate) {
		validateRequiredText(email, MAX_EMAIL_LENGTH, "이메일");
		validateRequiredText(address, MAX_ADDRESS_LENGTH, "배송 주소");
		validateRequiredText(postcode, MAX_POSTCODE_LENGTH, "우편번호");

		if (cutoffDate == null) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST, "주문 마감일을 입력해 주세요.");
		}
	}

	private static void validateRequiredText(String value, int maxLength, String subject) {
		if (value == null || value.isBlank()) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST, subject + "를 입력해 주세요.");
		}

		if (value.length() > maxLength) {
			throw new BusinessException(ErrorCode.INVALID_REQUEST,
				subject + "는 " + maxLength + "자 이하로 입력해 주세요.");
		}
	}
}
