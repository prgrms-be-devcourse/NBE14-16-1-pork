package com.gridsandcircles.global.jackson;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;

import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.json.JsonMapper;

@JsonTest
class KstLocalDateTimeJsonTest {

	private static final LocalDateTime THIRTEEN_O_CLOCK = LocalDateTime.of(2026, 11, 30, 13, 0);

	@Autowired
	private JsonMapper jsonMapper;

	record Sample(LocalDateTime createdAt, LocalDate cutoffDate) {
	}

	private LocalDateTime read(String value) {
		return jsonMapper.readValue("{\"createdAt\":\"" + value + "\"}", Sample.class).createdAt();
	}

	@Test
	@DisplayName("LocalDateTime은 초 단위와 +09:00을 붙여 응답하고, LocalDate는 날짜만 응답한다")
	void serialize() {
		Sample sample = new Sample(THIRTEEN_O_CLOCK.withNano(123_456_000), LocalDate.of(2026, 11, 30));

		String json = jsonMapper.writeValueAsString(sample);

		assertThat(json).isEqualTo("{\"createdAt\":\"2026-11-30T13:00:00+09:00\",\"cutoffDate\":\"2026-11-30\"}");
	}

	@Test
	@DisplayName("값이 없으면 null로 응답한다")
	void serializeNull() {
		assertThat(jsonMapper.writeValueAsString(new Sample(null, null)))
			.isEqualTo("{\"createdAt\":null,\"cutoffDate\":null}");
	}

	@Test
	@DisplayName("응답한 값을 다시 요청으로 보내면 같은 시각으로 읽는다")
	void roundTrip() {
		Sample sample = new Sample(THIRTEEN_O_CLOCK, LocalDate.of(2026, 11, 30));

		Sample read = jsonMapper.readValue(jsonMapper.writeValueAsString(sample), Sample.class);

		assertThat(read).isEqualTo(sample);
	}

	@Test
	@DisplayName("시간대가 없는 값은 한국 시간으로 읽는다")
	void readWithoutOffset() {
		assertThat(read("2026-11-30T13:00:00")).isEqualTo(THIRTEEN_O_CLOCK);
	}

	@Test
	@DisplayName("다른 시간대의 값은 한국 시간으로 바꿔 읽는다")
	void readOtherOffset() {
		assertThat(read("2026-11-30T04:00:00Z")).isEqualTo(THIRTEEN_O_CLOCK);
	}

	@Test
	@DisplayName("형식이 틀리면 InvalidFormatException이 발생한다")
	void readInvalid() {
		assertThatThrownBy(() -> read("2026/11/30 13:00")).isInstanceOf(InvalidFormatException.class);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"2026-02-30T13:00:00+09:00",
		"2026-02-29T13:00:00",
		"2026-04-31T13:00:00",
		"2026-11-26T24:00:00"
	})
	@DisplayName("존재하지 않는 날짜·시간은 보정하지 않고 InvalidFormatException이 발생한다")
	void readNonExistentDateTime(String value) {
		assertThatThrownBy(() -> read(value)).isInstanceOf(InvalidFormatException.class);
	}

	@Test
	@DisplayName("윤년의 2월 29일은 그대로 읽는다")
	void readLeapDay() {
		assertThat(read("2028-02-29T13:00:00+09:00")).isEqualTo(LocalDateTime.of(2028, 2, 29, 13, 0));
	}
}
