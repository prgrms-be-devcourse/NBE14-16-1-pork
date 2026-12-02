package com.gridsandcircles.notification.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.gridsandcircles.notification.sse.SseEmitterRegistry;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "관리자 알림", description = "관리자 실시간 알림 API")
@RestController
@RequestMapping("/api/v1/admin/notifications")
@RequiredArgsConstructor
public class AdminNotificationController {

	private final SseEmitterRegistry sseEmitterRegistry;

	/**
	 * SSE는 이벤트가 계속 이어지는 응답이라 공통 응답 형식({code, message, content})을 쓰지 않는다.
	 */
	@Operation(
		summary = "주문 알림 구독",
		description = "SSE 연결을 연다. 연결되면 connect 이벤트를, 새 주문이 생기면 order-created 이벤트를 보낸다.")
	@GetMapping(value = "/subscribe", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public SseEmitter subscribe() {
		return sseEmitterRegistry.subscribe();
	}
}
