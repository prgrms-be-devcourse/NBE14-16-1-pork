package com.gridsandcircles.global.jackson;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.TemporalAccessor;

import org.springframework.boot.jackson.JacksonComponent;

import com.gridsandcircles.BackendApplication;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

@JacksonComponent
public class KstLocalDateTimeJson {

	private static final DateTimeFormatter WRITE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");
	private static final DateTimeFormatter READ_FORMAT = new DateTimeFormatterBuilder()
		.append(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
		.optionalStart()
		.appendOffsetId()
		.optionalEnd()
		.toFormatter()
		.withResolverStyle(ResolverStyle.STRICT);

	public static class Serializer extends ValueSerializer<LocalDateTime> {

		@Override
		public void serialize(LocalDateTime value, JsonGenerator generator, SerializationContext context) {
			generator.writeString(value.atZone(BackendApplication.TIME_ZONE).format(WRITE_FORMAT));
		}
	}

	public static class Deserializer extends ValueDeserializer<LocalDateTime> {

		@Override
		public LocalDateTime deserialize(JsonParser parser, DeserializationContext context) {
			String text = parser.getValueAsString();
			if (text == null) {
				return (LocalDateTime)context.handleUnexpectedToken(LocalDateTime.class, parser);
			}
			try {
				TemporalAccessor parsed = READ_FORMAT.parseBest(text, OffsetDateTime::from, LocalDateTime::from);
				if (parsed instanceof OffsetDateTime offsetDateTime) {
					return offsetDateTime.atZoneSameInstant(BackendApplication.TIME_ZONE).toLocalDateTime();
				}
				return (LocalDateTime)parsed;
			} catch (DateTimeParseException e) {
				return (LocalDateTime)context.handleWeirdStringValue(LocalDateTime.class, text,
					"날짜·시간 형식이 올바르지 않습니다. 예) 2026-11-26T13:00:00+09:00");
			}
		}
	}
}
