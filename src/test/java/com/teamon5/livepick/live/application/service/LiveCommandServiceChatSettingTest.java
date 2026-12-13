package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.repository.LiveOutboxRepository;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;

class LiveCommandServiceChatSettingTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);
  private static final UUID SHOP_ID = UUID.randomUUID();

  private final LiveRepository liveRepository = mock(LiveRepository.class);
  private final LiveOutboxRepository liveOutboxRepository = mock(LiveOutboxRepository.class);
  private final LiveCommandService service =
      new LiveCommandServiceImpl(liveRepository, liveOutboxRepository);

  @Test
  void 같은_쇼핑몰의_라이브면_채팅_설정을_바꾸고_저장한다() {
    Live live = createLive(SHOP_ID);
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    Live result = service.changeChatEnabled(SHOP_ID, live.getLiveUuid(), false);

    assertThat(result.isChatEnabled()).isFalse();
    verify(liveRepository).save(live);
  }

  @Test
  void 다른_쇼핑몰의_라이브면_404이고_저장하지_않는다() {
    Live live = createLive(UUID.randomUUID());
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    assertThatThrownBy(() -> service.changeChatEnabled(SHOP_ID, live.getLiveUuid(), false))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
    verify(liveRepository, never()).save(any());
  }

  @Test
  void 없는_라이브면_404이다() {
    UUID liveUuid = UUID.randomUUID();
    when(liveRepository.findByLiveUuid(liveUuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.changeChatEnabled(SHOP_ID, liveUuid, false))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
  }

  @Test
  void 종료된_라이브면_409이고_저장하지_않는다() {
    Live live = createLive(SHOP_ID);
    live.start(NOW);
    live.end(NOW, LiveEndReason.SELLER_ENDED, UUID.randomUUID());
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    assertThatThrownBy(() -> service.changeChatEnabled(SHOP_ID, live.getLiveUuid(), false))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.CHAT_SETTING_NOT_ALLOWED);
    verify(liveRepository, never()).save(any());
  }

  @Test
  void 저장_중_버전이_충돌하면_409이다() {
    Live live = createLive(SHOP_ID);
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));
    doThrow(new OptimisticLockingFailureException("conflict"))
        .when(liveRepository).save(live);

    assertThatThrownBy(() -> service.changeChatEnabled(SHOP_ID, live.getLiveUuid(), false))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_VERSION_CONFLICT);
  }

  private Live createLive(UUID shopId) {
    return Live.create(shopId, UUID.randomUUID(), LiveCategory.FASHION, null, "첫 방송", null,
        NOW.plusHours(1), NOW.plusHours(2), NOW);
  }
}
