package com.gridsandcircles.shipment.scheduler;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.test.context.ActiveProfiles;

import com.gridsandcircles.global.config.SchedulingConfig;

@SpringBootTest
@ActiveProfiles("test")
class ShipmentSchedulingProfileTest {

	@Autowired
	private ApplicationContext applicationContext;

	@Test
	@DisplayName("테스트 환경에서는 스케줄러의 자동 실행을 활성화하지 않는다")
	void disableAutomaticSchedulingInTestProfile() {
		assertThat(applicationContext.getBeansOfType(SchedulingConfig.class))
			.isEmpty();

		assertThat(applicationContext.getBeansOfType(
			ScheduledAnnotationBeanPostProcessor.class))
			.isEmpty();

		assertThat(applicationContext.getBeansOfType(ShipmentScheduler.class))
			.hasSize(1);
	}
}
