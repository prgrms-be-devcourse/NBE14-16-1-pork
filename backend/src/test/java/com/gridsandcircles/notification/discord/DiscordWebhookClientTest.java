package com.gridsandcircles.notification.discord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

import com.sun.net.httpserver.HttpServer;

class DiscordWebhookClientTest {

	private HttpServer server;

	@AfterEach
	void stopServer() {
		if (server != null) {
			server.stop(0);
		}
	}

	private String startServer(int status, AtomicReference<String> receivedBody, AtomicReference<String> contentType)
		throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/webhook", exchange -> {
			receivedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
			exchange.sendResponseHeaders(status, -1);
			exchange.close();
		});
		server.start();
		return "http://127.0.0.1:" + server.getAddress().getPort() + "/webhook";
	}

	@Test
	@DisplayName("웹훅 주소로 제목·내용·색을 담은 임베드 JSON을 POST한다")
	void sendPostsEmbed() throws IOException {
		AtomicReference<String> body = new AtomicReference<>();
		AtomicReference<String> contentType = new AtomicReference<>();
		DiscordWebhookClient client = new DiscordWebhookClient(startServer(204, body, contentType));

		client.send(new DiscordMessage("새 주문 #1", "**총액** 10,000원", 0x2ECC71));

		assertThat(contentType.get()).startsWith("application/json");
		assertThat(body.get())
			.startsWith("{\"embeds\":[{")
			.contains("\"title\":\"새 주문 #1\"", "\"description\":\"**총액** 10,000원\"", "\"color\":3066993");
	}

	@Test
	@DisplayName("Discord가 오류로 응답하면 예외를 던진다")
	void sendThrowsWhenDiscordFails() throws IOException {
		DiscordWebhookClient client = new DiscordWebhookClient(
			startServer(500, new AtomicReference<>(), new AtomicReference<>()));

		assertThatThrownBy(() -> client.send(new DiscordMessage("새 주문 #1", "**총액** 10,000원", 0)))
			.isInstanceOf(RestClientException.class);
	}

	@Test
	@DisplayName("웹훅 주소가 비어 있으면 비활성 상태다")
	void disabledWhenUrlBlank() {
		assertThat(new DiscordWebhookClient("").isEnabled()).isFalse();
		assertThat(new DiscordWebhookClient("http://127.0.0.1/webhook").isEnabled()).isTrue();
	}
}
