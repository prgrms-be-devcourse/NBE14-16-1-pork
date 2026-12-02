package com.gridsandcircles.notification.sse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.io.IOException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

class SseEmitterRegistryTest {

	private final SseEmitterRegistry registry = new SseEmitterRegistry();

	@Test
	@DisplayName("구독하면 연결이 등록되고 시간 제한이 설정된다")
	void subscribe() {
		SseEmitter emitter = registry.subscribe();

		assertThat(registry.countEmitters()).isEqualTo(1);
		assertThat(emitter.getTimeout()).isEqualTo(SseEmitterRegistry.TIMEOUT_MILLIS);
	}

	@Test
	@DisplayName("알림은 등록된 모든 연결에 보낸다")
	void broadcast() {
		FakeEmitter first = new FakeEmitter(false);
		FakeEmitter second = new FakeEmitter(false);
		registry.add(first);
		registry.add(second);

		registry.broadcast("order-created", "data");

		assertThat(first.sendCount).isEqualTo(1);
		assertThat(second.sendCount).isEqualTo(1);
	}

	@Test
	@DisplayName("보내기에 실패한 연결은 정리하고, 나머지 연결에는 계속 보낸다")
	void broadcastRemovesBrokenEmitter() {
		FakeEmitter broken = new FakeEmitter(true);
		FakeEmitter healthy = new FakeEmitter(false);
		registry.add(broken);
		registry.add(healthy);

		assertThatCode(() -> registry.broadcast("order-created", "data")).doesNotThrowAnyException();

		assertThat(healthy.sendCount).isEqualTo(1);
		assertThat(registry.countEmitters()).isEqualTo(1);
	}

	@Test
	@DisplayName("하트비트를 보내다 끊긴 연결을 발견하면 정리한다")
	void sendHeartbeatRemovesBrokenEmitter() {
		registry.add(new FakeEmitter(true));

		registry.sendHeartbeat();

		assertThat(registry.countEmitters()).isZero();
	}

	// 실제 네트워크 없이 전송 성공·실패를 흉내 낸다
	private static class FakeEmitter extends SseEmitter {

		private final boolean isBroken;
		private int sendCount;

		FakeEmitter(boolean isBroken) {
			this.isBroken = isBroken;
		}

		@Override
		public void send(SseEventBuilder builder) throws IOException {
			if (isBroken) {
				throw new IOException("Broken pipe");
			}
			sendCount++;
		}
	}
}
