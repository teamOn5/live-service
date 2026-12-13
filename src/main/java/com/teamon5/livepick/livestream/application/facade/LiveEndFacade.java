package com.teamon5.livepick.livestream.application.facade;

import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.model.Live;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveEndFacade {

  private final ShopPermissionService shopPermissionService;
  private final LiveQueryService liveQueryService;
  private final LiveCommandService liveCommandService;

  // 쇼핑몰 관리자 확인은 외부 호출이므로 상태 전이 전에 한다. 방송 중이 아니면 상태 전이에서 409가 난다.
  public Live end(UUID userId, UUID liveUuid) {
    ShopLiveResult live = liveQueryService.getShopLive(liveUuid);
    shopPermissionService.validateWritable(live.shopId(), userId);
    return liveCommandService.endBySeller(liveUuid, userId);
  }
}
