package com.gridsandcircles.notification.discord;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class DiscordWebhookClient {

	private static final Duration TIMEOUT = Duration.ofSeconds(3);

	private final String webhookUrl;
	private final RestClient restClient;

	public DiscordWebhookClient(@Value("${discord.webhook-url:}") String webhookUrl) {
		this.webhookUrl = webhookUrl;
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(TIMEOUT);
		requestFactory.setReadTimeout(TIMEOUT);
		this.restClient = RestClient.builder().requestFactory(requestFactory).build();
	}

	public boolean isEnabled() {
		return !webhookUrl.isBlank();
	}

	public void send(DiscordMessage message) {
		Map<String, Object> embed = Map.of(
			"title", message.title(),
			"description", message.description(),
			"color", message.color());
		restClient.post()
			.uri(webhookUrl)
			.contentType(MediaType.APPLICATION_JSON)
			.body(Map.of("embeds", List.of(embed)))
			.retrieve()
			.toBodilessEntity();
	}
}
