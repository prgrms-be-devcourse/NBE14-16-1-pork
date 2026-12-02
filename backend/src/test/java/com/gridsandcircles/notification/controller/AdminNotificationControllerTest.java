package com.gridsandcircles.notification.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.gridsandcircles.notification.sse.SseEmitterRegistry;

@WebMvcTest(AdminNotificationController.class)
@Import(SseEmitterRegistry.class)
@ActiveProfiles("test")
class AdminNotificationControllerTest {

	private static final String SUBSCRIBE_URL = "/api/v1/admin/notifications/subscribe";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private SseEmitterRegistry sseEmitterRegistry;

	private MvcResult subscribe() throws Exception {
		return mockMvc.perform(get(SUBSCRIBE_URL).accept(MediaType.TEXT_EVENT_STREAM))
			.andExpect(status().isOk())
			.andExpect(request().asyncStarted())
			.andReturn();
	}

	@Test
	@DisplayName("GET /api/v1/admin/notifications/subscribe - SSE 연결을 열고 connect 이벤트를 보낸다")
	void subscribeSendsConnectEvent() throws Exception {
		MvcResult result = subscribe();

		assertThat(result.getResponse().getContentType()).startsWith(MediaType.TEXT_EVENT_STREAM_VALUE);
		assertThat(result.getResponse().getContentAsString()).contains("event:connect", "data: connected");
	}

	@Test
	@DisplayName("연결된 관리자에게 보낸 알림이 SSE 이벤트로 전달된다")
	void broadcastToSubscriber() throws Exception {
		MvcResult result = subscribe();

		sseEmitterRegistry.broadcast("order-created", "new-order");

		assertThat(result.getResponse().getContentAsString()).contains("event:order-created", "data: new-order");
	}
}
