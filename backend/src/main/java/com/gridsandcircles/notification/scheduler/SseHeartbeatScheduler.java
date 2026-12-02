package com.gridsandcircles.notification.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.gridsandcircles.notification.sse.SseEmitterRegistry;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class SseHeartbeatScheduler {

	private final SseEmitterRegistry sseEmitterRegistry;

	// 알림이 한동안 없어도 프록시·브라우저가 연결을 끊지 않도록 30초마다 신호를 보낸다
	@Scheduled(fixedRate = 30_000)
	public void sendHeartbeat() {
		sseEmitterRegistry.sendHeartbeat();
	}
}
