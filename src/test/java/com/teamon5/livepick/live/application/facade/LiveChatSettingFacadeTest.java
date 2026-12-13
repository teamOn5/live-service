package com.teamon5.livepick.live.application.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.dto.LiveChatSettingResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.livestream.application.client.LiveRealtimePublisher;
import com.teamon5.livepick.livestream.domain.enums.LiveRealtimeAudience;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class LiveChatSettingFacadeTest {

  private static final UUID USER_ID = UUID.randomUUID();
  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  private final ShopPermissionService shopPermissionService = mock(ShopPermissionService.class);
  private final LiveCommandService liveCommandService = mock(LiveCommandService.class);
  private final LiveRealtimePublisher liveRealtimePublisher = mock(LiveRealtimePublisher.class);
  private final LiveChatSettingFacade facade = new LiveChatSettingFacade(shopPermissionService,
      new TransactionTemplate(mock(PlatformTransactionManager.class)), liveCommandService,
      liveRealtimePublisher);

  @Test
  void 방송_중이면_채팅_설정을_바꾸고_시청자에게_CHAT_SETTING_CHANGED를_보낸다() {
    Live live = live(true);
    live.changeChatEnabled(false, NOW);
    when(liveCommandService.changeChatEnabled(SHOP_ID, live.getLiveUuid(), false))
        .thenReturn(live);

    LiveChatSettingResult result = facade.changeChatEnabled(SHOP_ID, live.getLiveUuid(),
        USER_ID, false);

    verify(shopPermissionService).validateWritable(SHOP_ID, USER_ID);
    verify(liveRealtimePublisher).publish(live.getLiveUuid(), LiveRealtimeAudience.VIEWERS,
        "CHAT_SETTING_CHANGED", Map.of("chat_enabled", false));
    assertThat(result.liveId()).isEqualTo(live.getLiveUuid());
    assertThat(result.chatEnabled()).isFalse();
  }

  @Test
  void 일시정지_중에도_시청자에게_CHAT_SETTING_CHANGED를_보낸다() {
    Live live = live(true);
    live.pause(NOW);
    live.changeChatEnabled(true, NOW);
    when(liveCommandService.changeChatEnabled(SHOP_ID, live.getLiveUuid(), true))
        .thenReturn(live);

    facade.changeChatEnabled(SHOP_ID, live.getLiveUuid(), USER_ID, true);

    verify(liveRealtimePublisher).publish(live.getLiveUuid(), LiveRealtimeAudience.VIEWERS,
        "CHAT_SETTING_CHANGED", Map.of("chat_enabled", true));
  }

  @Test
  void 방송_대기_중이면_채팅_설정은_바꾸고_시청자에게는_알리지_않는다() {
    Live live = live(false);
    live.changeChatEnabled(false, NOW);
    when(liveCommandService.changeChatEnabled(SHOP_ID, live.getLiveUuid(), false))
        .thenReturn(live);

    LiveChatSettingResult result = facade.changeChatEnabled(SHOP_ID, live.getLiveUuid(),
        USER_ID, false);

    assertThat(result.chatEnabled()).isFalse();
    verifyNoInteractions(liveRealtimePublisher);
  }

  @Test
  void 쇼핑몰_관리자가_아니면_403이고_변경하지_않고_알리지_않는다() {
    UUID liveUuid = UUID.randomUUID();
    doThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
        .when(shopPermissionService).validateWritable(SHOP_ID, USER_ID);

    assertThatThrownBy(() -> facade.changeChatEnabled(SHOP_ID, liveUuid, USER_ID, false))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
    verify(liveCommandService, never()).changeChatEnabled(any(), any(), any(Boolean.class));
    verifyNoInteractions(liveRealtimePublisher);
  }

  private Live live(boolean start) {
    Live live = Live.create(SHOP_ID, USER_ID, LiveCategory.FASHION, null, "첫 방송", null,
        NOW.plusHours(1), NOW.plusHours(2), NOW);
    if (start) {
      live.start(NOW);
    }
    return live;
  }
}
