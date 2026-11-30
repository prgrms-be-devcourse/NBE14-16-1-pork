package com.gridsandcircles.global.config;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.springframework.boot.jackson.JacksonComponent;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

@JacksonComponent
public class LocalDateTimeSerializer extends ValueSerializer<LocalDateTime> {

	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
	private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

	@Override
	public void serialize(LocalDateTime value, JsonGenerator generator, SerializationContext context) {
		generator.writeString(value.atZone(SEOUL).format(FORMATTER));
	}
}
