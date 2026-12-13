package com.teamon5.livepick.livestream.application.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.dto.ShopLiveResult;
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
import org.mockito.InOrder;

class LivePreflightFacadeTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();
  private static final UUID LIVE_ID = UUID.randomUUID();
  private static final LocalDateTime START = LocalDateTime.of(2099, 12, 1, 20, 0);
  private static final ShopLiveResult LIVE =
      new ShopLiveResult(LIVE_ID, SHOP_ID, LiveStatus.CREATED, START, false);

  private final ShopPermissionService shopPermissionService = mock(ShopPermissionService.class);
  private final LiveQueryService liveQueryService = mock(LiveQueryService.class);
  private final LiveStreamService liveStreamService = mock(LiveStreamService.class);
  private final LivePreflightFacade facade =
      new LivePreflightFacade(shopPermissionService, liveQueryService, liveStreamService);

  @Test
  void 라이브의_쇼핑몰로_권한을_확인한_뒤_송출_점검_결과를_만든다() {
    LivePreflightResult preflight = new LivePreflightResult(LIVE_ID, LiveStatus.CREATED, START,
        "sk_abc", "rtmp://ingest/live", false, false,
        PreflightBlockedReason.BEFORE_SCHEDULED_START, null);
    when(liveQueryService.getShopLive(LIVE_ID)).thenReturn(LIVE);
    when(liveStreamService.preflight(LIVE)).thenReturn(preflight);

    assertThat(facade.get(USER_ID, LIVE_ID)).isSameAs(preflight);
    InOrder inOrder = inOrder(liveQueryService, shopPermissionService, liveStreamService);
    inOrder.verify(liveQueryService).getShopLive(LIVE_ID);
    inOrder.verify(shopPermissionService).validateWritable(SHOP_ID, USER_ID);
    inOrder.verify(liveStreamService).preflight(LIVE);
  }

  @Test
  void 라이브_쇼핑몰의_관리자가_아니면_송출_정보를_조회하지_않고_403() {
    when(liveQueryService.getShopLive(LIVE_ID)).thenReturn(LIVE);
    doThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
        .when(shopPermissionService).validateWritable(SHOP_ID, USER_ID);

    assertThatThrownBy(() -> facade.get(USER_ID, LIVE_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
    verifyNoInteractions(liveStreamService);
  }

  @Test
  void 라이브가_없으면_권한과_송출_정보를_조회하지_않고_404() {
    when(liveQueryService.getShopLive(LIVE_ID))
        .thenThrow(new BusinessException(LiveErrorCode.LIVE_NOT_FOUND));

    assertThatThrownBy(() -> facade.get(USER_ID, LIVE_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
    verifyNoInteractions(shopPermissionService, liveStreamService);
  }
}
