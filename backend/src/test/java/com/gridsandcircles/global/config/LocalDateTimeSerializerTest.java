package com.gridsandcircles.global.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@ActiveProfiles("test")
class LocalDateTimeSerializerTest {

	@Autowired
	private JsonMapper jsonMapper;

	record Sample(LocalDateTime createdAt, LocalDate cutoffDate) {
	}

	@Test
	@DisplayName("LocalDateTime은 초 단위와 +09:00을 붙여 응답하고, LocalDate는 날짜만 응답한다")
	void serialize() {
		Sample sample = new Sample(LocalDateTime.of(2026, 11, 26, 13, 0, 0, 123_456_000), LocalDate.of(2026, 11, 26));

		String json = jsonMapper.writeValueAsString(sample);

		assertThat(json).isEqualTo("{\"createdAt\":\"2026-11-26T13:00:00+09:00\",\"cutoffDate\":\"2026-11-26\"}");
	}

	@Test
	@DisplayName("값이 없으면 null로 응답한다")
	void serializeNull() {
		String json = jsonMapper.writeValueAsString(new Sample(null, null));

		assertThat(json).isEqualTo("{\"createdAt\":null,\"cutoffDate\":null}");
	}
}
