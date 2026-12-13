package com.teamon5.livepick.livestream.application.facade;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveEndFacadeTest {

  private static final UUID USER_ID = UUID.randomUUID();
  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID LIVE_ID = UUID.randomUUID();
  private static final LocalDateTime START = LocalDateTime.of(2099, 12, 1, 20, 0);

  private final ShopPermissionService shopPermissionService = mock(ShopPermissionService.class);
  private final LiveQueryService liveQueryService = mock(LiveQueryService.class);
  private final LiveCommandService liveCommandService = mock(LiveCommandService.class);
  private final LiveEndFacade facade = new LiveEndFacade(shopPermissionService,
      liveQueryService, liveCommandService);

  @Test
  void 쇼핑몰_관리자이면_방송을_판매자_종료로_바꾼다() {
    when(liveQueryService.getShopLive(LIVE_ID)).thenReturn(live(LiveStatus.RUNNING));

    facade.end(USER_ID, LIVE_ID);

    verify(shopPermissionService).validateWritable(SHOP_ID, USER_ID);
    verify(liveCommandService).endBySeller(LIVE_ID, USER_ID);
  }

  @Test
  void 쇼핑몰_관리자가_아니면_403이고_종료하지_않는다() {
    when(liveQueryService.getShopLive(LIVE_ID)).thenReturn(live(LiveStatus.RUNNING));
    doThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
        .when(shopPermissionService).validateWritable(SHOP_ID, USER_ID);

    assertThatThrownBy(() -> facade.end(USER_ID, LIVE_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
    verify(liveCommandService, never()).endBySeller(any(), any());
  }

  @Test
  void 방송_중이_아니면_상태_전이에서_409가_그대로_전달된다() {
    when(liveQueryService.getShopLive(LIVE_ID)).thenReturn(live(LiveStatus.READY));
    doThrow(new BusinessException(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION))
        .when(liveCommandService).endBySeller(LIVE_ID, USER_ID);

    assertThatThrownBy(() -> facade.end(USER_ID, LIVE_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
  }

  private ShopLiveResult live(LiveStatus status) {
    return new ShopLiveResult(LIVE_ID, SHOP_ID, status, START, false);
  }
}
