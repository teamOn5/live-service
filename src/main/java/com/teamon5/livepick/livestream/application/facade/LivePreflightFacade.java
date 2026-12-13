package com.teamon5.livepick.livestream.application.facade;

import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.livestream.application.dto.LivePreflightResult;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LivePreflightFacade {

  private final ShopPermissionService shopPermissionService;
  private final LiveQueryService liveQueryService;
  private final LiveStreamService liveStreamService;

  // 경로에 쇼핑몰 ID가 없으므로 라이브의 쇼핑몰을 먼저 찾고, 송출 키를 돌려주므로 그 쇼핑몰 관리자인지 확인한다.
  public LivePreflightResult get(UUID userId, UUID liveUuid) {
    ShopLiveResult live = liveQueryService.getShopLive(liveUuid);
    shopPermissionService.validateWritable(live.shopId(), userId);
    return liveStreamService.preflight(live);
  }
}
