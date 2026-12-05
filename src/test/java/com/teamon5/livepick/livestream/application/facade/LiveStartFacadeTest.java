package com.teamon5.livepick.livestream.application.facade;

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
import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.livestream.application.dto.LivePreflightResult;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import com.teamon5.livepick.livestream.domain.enums.PreflightBlockedReason;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveStartFacadeTest {

  private static final UUID USER_ID = UUID.randomUUID();
  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID LIVE_ID = UUID.randomUUID();
  private static final LocalDateTime START = LocalDateTime.of(2099, 12, 1, 20, 0);

  private final ShopPermissionService shopPermissionService = mock(ShopPermissionService.class);
  private final LiveQueryService liveQueryService = mock(LiveQueryService.class);
  private final LiveStreamService liveStreamService = mock(LiveStreamService.class);
  private final LiveCommandService liveCommandService = mock(LiveCommandService.class);
  private final LiveStartFacade facade = new LiveStartFacade(shopPermissionService,
      liveQueryService, liveStreamService, liveCommandService);

  @Test
  void 시작_가능하면_방송을_시작한다() {
    ShopLiveResult live = live(LiveStatus.READY);
    when(liveQueryService.getShopLive(LIVE_ID)).thenReturn(live);
    when(liveStreamService.preflight(live)).thenReturn(preflight(LiveStatus.READY, true, null));

    facade.start(USER_ID, LIVE_ID);

    verify(shopPermissionService).validateWritable(SHOP_ID, USER_ID);
    verify(liveCommandService).start(LIVE_ID);
  }

  @Test
  void 시작_조건이_맞지_않으면_409이고_시작하지_않는다() {
    ShopLiveResult live = live(LiveStatus.CREATED);
    when(liveQueryService.getShopLive(LIVE_ID)).thenReturn(live);
    when(liveStreamService.preflight(live)).thenReturn(
        preflight(LiveStatus.CREATED, false, PreflightBlockedReason.INGEST_NOT_CONNECTED));

    assertThatThrownBy(() -> facade.start(USER_ID, LIVE_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    verify(liveCommandService, never()).start(any());
  }

  @Test
  void 방송_중인_라이브는_시작하지_않고_409() {
    ShopLiveResult live = live(LiveStatus.RUNNING);
    when(liveQueryService.getShopLive(LIVE_ID)).thenReturn(live);
    when(liveStreamService.preflight(live)).thenReturn(preflight(LiveStatus.RUNNING, false, null));

    assertThatThrownBy(() -> facade.start(USER_ID, LIVE_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    verify(liveCommandService, never()).start(any());
  }

  @Test
  void 쇼핑몰_관리자가_아니면_403이고_점검과_시작을_하지_않는다() {
    ShopLiveResult live = live(LiveStatus.READY);
    when(liveQueryService.getShopLive(LIVE_ID)).thenReturn(live);
    doThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
        .when(shopPermissionService).validateWritable(SHOP_ID, USER_ID);

    assertThatThrownBy(() -> facade.start(USER_ID, LIVE_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
    verifyNoInteractions(liveStreamService, liveCommandService);
  }

  private ShopLiveResult live(LiveStatus status) {
    return new ShopLiveResult(LIVE_ID, SHOP_ID, status, START, false);
  }

  private LivePreflightResult preflight(LiveStatus status, boolean canStart,
      PreflightBlockedReason blockedReason) {
    return new LivePreflightResult(LIVE_ID, status, START, "sk_abc", "rtmps://ingest/live",
        blockedReason != PreflightBlockedReason.INGEST_NOT_CONNECTED, canStart, blockedReason,
        null);
  }
}
