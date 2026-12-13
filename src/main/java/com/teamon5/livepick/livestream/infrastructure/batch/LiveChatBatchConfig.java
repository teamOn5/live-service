package com.teamon5.livepick.livestream.infrastructure.batch;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// 테스트 프로필처럼 Redis가 없는 환경에서는 주기 저장을 끈다.
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "live.chat.batch.enabled", havingValue = "true",
    matchIfMissing = true)
public class LiveChatBatchConfig {
}
