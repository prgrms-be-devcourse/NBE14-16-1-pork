package com.gridsandcircles.notification.sse;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter.SseEventBuilder;

import lombok.extern.slf4j.Slf4j;

/**
 * 알림을 받으려고 접속한 관리자들의 SSE 연결을 관리한다.
 * 연결은 서버 메모리에만 있으므로 서버를 여러 대 띄우면 각 서버에 접속한 관리자에게만 알림이 간다.
 */
@Slf4j
@Component
public class SseEmitterRegistry {

	// 연결이 오래 유지되면 프록시가 끊을 수 있어 30분마다 새로 연결한다. (브라우저 EventSource가 자동으로 다시 연결한다)
	static final long TIMEOUT_MILLIS = 30 * 60 * 1000L;
	static final String CONNECT_EVENT = "connect";

	private final Set<SseEmitter> emitters = ConcurrentHashMap.newKeySet();

	public SseEmitter subscribe() {
		SseEmitter emitter = new SseEmitter(TIMEOUT_MILLIS);
		emitter.onCompletion(() -> emitters.remove(emitter));
		// 시간이 다 되면 연결을 정상 종료한다. 그대로 두면 타임아웃 예외가 JSON 오류 응답으로 처리되려다 실패한다
		emitter.onTimeout(emitter::complete);
		emitter.onError(error -> emitters.remove(emitter));
		emitters.add(emitter);

		// 연결 직후 이벤트를 하나 보내 응답을 바로 시작한다. 아무것도 보내지 않으면 첫 알림 전까지 연결이 열리지 않은 것처럼 보인다
		send(emitter, SseEmitter.event().name(CONNECT_EVENT).data("connected"));
		return emitter;
	}

	public void broadcast(String eventName, Object data) {
		emitters.forEach(emitter -> send(emitter, SseEmitter.event().name(eventName).data(data)));
	}

	/**
	 * 주석 한 줄을 보내 연결이 살아 있게 하고, 이미 끊긴 연결을 정리한다. 브라우저는 주석을 이벤트로 받지 않는다.
	 */
	public void sendHeartbeat() {
		emitters.forEach(emitter -> send(emitter, SseEmitter.event().comment("heartbeat")));
	}

	int countEmitters() {
		return emitters.size();
	}

	void add(SseEmitter emitter) {
		emitters.add(emitter);
	}

	// 한 연결에서 실패해도 다른 관리자에게는 계속 보내고, 주문 처리에도 영향을 주지 않도록 예외를 밖으로 던지지 않는다
	private void send(SseEmitter emitter, SseEventBuilder event) {
		try {
			emitter.send(event);
		} catch (IOException | IllegalStateException exception) {
			log.debug("SSE 전송 실패로 연결을 정리한다: {}", exception.getMessage());
			emitters.remove(emitter);
			emitter.complete();
		}
	}
}
