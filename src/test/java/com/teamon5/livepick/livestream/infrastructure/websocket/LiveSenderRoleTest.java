package com.teamon5.livepick.livestream.infrastructure.websocket;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import org.junit.jupiter.api.Test;

class LiveSenderRoleTest {

  @Test
  void 토큰_역할_SELLER는_판매자_MANAGER는_관리자_나머지는_시청자로_본다() {
    assertThat(LiveHandshakeInterceptor.senderRoleOf("SELLER")).isEqualTo(ChatSenderRole.SELLER);
    assertThat(LiveHandshakeInterceptor.senderRoleOf("MANAGER")).isEqualTo(ChatSenderRole.ADMIN);
    assertThat(LiveHandshakeInterceptor.senderRoleOf("MEMBER")).isEqualTo(ChatSenderRole.VIEWER);
    assertThat(LiveHandshakeInterceptor.senderRoleOf(null)).isEqualTo(ChatSenderRole.VIEWER);
  }
}
