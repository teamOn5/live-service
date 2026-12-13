package com.teamon5.livepick.live.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.domain.enums.LiveCancelReason;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.Live;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveChatSettingTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  @Test
  void 방송_대기_중에도_채팅_설정을_끄고_켤_수_있다() {
    Live live = createLive();

    live.changeChatEnabled(false, NOW);
    assertThat(live.isChatEnabled()).isFalse();

    live.changeChatEnabled(true, NOW);
    assertThat(live.isChatEnabled()).isTrue();
  }

  @Test
  void 방송_중과_일시정지_중에도_채팅_설정을_바꿀_수_있다() {
    Live running = createLive();
    running.start(NOW);
    running.changeChatEnabled(false, NOW);
    assertThat(running.isChatEnabled()).isFalse();

    Live paused = createLive();
    paused.start(NOW);
    paused.pause(NOW);
    paused.changeChatEnabled(false, NOW);
    assertThat(paused.isChatEnabled()).isFalse();
  }

  @Test
  void 준비됨_종료_취소된_라이브는_채팅_설정을_바꿀_수_없다() {
    Live ready = createLive();
    ready.ready(NOW);

    Live terminated = createLive();
    terminated.start(NOW);
    terminated.end(NOW, LiveEndReason.SELLER_ENDED, UUID.randomUUID());

    Live canceled = createLive();
    canceled.cancel(NOW, LiveCancelReason.SELLER_CANCELED, UUID.randomUUID());

    assertThatThrownBy(() -> ready.changeChatEnabled(false, NOW))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.CHAT_SETTING_NOT_ALLOWED);
    assertThatThrownBy(() -> terminated.changeChatEnabled(false, NOW))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.CHAT_SETTING_NOT_ALLOWED);
    assertThatThrownBy(() -> canceled.changeChatEnabled(false, NOW))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.CHAT_SETTING_NOT_ALLOWED);
    assertThat(terminated.isChatEnabled()).isTrue();
  }

  private Live createLive() {
    return Live.create(UUID.randomUUID(), UUID.randomUUID(), LiveCategory.FASHION, null,
        "첫 방송", null, NOW.plusHours(1), NOW.plusHours(2), NOW);
  }
}
