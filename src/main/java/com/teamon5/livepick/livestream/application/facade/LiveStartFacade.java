package com.teamon5.livepick.livestream.application.facade;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.livestream.application.dto.LivePreflightResult;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveStartFacade {

  private final ShopPermissionService shopPermissionService;
  private final LiveQueryService liveQueryService;
  private final LiveStreamService liveStreamService;
  private final LiveCommandService liveCommandService;

  // 시작 가능 여부는 사전 점검과 같은 기준으로 판단한다. 막힌 사유는 사전 점검의 blockedReason으로 확인한다.
  public void start(UUID userId, UUID liveUuid) {
    ShopLiveResult live = liveQueryService.getShopLive(liveUuid);
    shopPermissionService.validateWritable(live.shopId(), userId);
    LivePreflightResult preflight = liveStreamService.preflight(live);
    if (!preflight.canStart()) {
      throw new BusinessException(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    }
    liveCommandService.start(liveUuid);
  }
}
