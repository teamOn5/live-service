package com.teamon5.livepick.live.application.facade;

import com.teamon5.livepick.live.application.dto.LiveCreateCommand;
import com.teamon5.livepick.live.application.dto.LiveCreateResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponService;
import com.teamon5.livepick.liveproduct.application.service.LiveProductService;
import com.teamon5.livepick.livestream.application.dto.LiveStreamResult;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import com.teamon5.livepick.media.application.service.MediaQueryService;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LiveCreateFacade {

  private final ShopPermissionService shopPermissionService;
  private final MediaQueryService mediaQueryService;
  private final LiveCommandService liveCommandService;
  private final LiveProductService liveProductService;
  private final LiveCouponService liveCouponService;
  private final LiveStreamService liveStreamService;

  // 방송·상품·쿠폰·송출 정보를 한 트랜잭션으로 저장해서 일부만 남지 않게 한다.
  @Transactional
  public LiveCreateResult create(LiveCreateCommand command) {
    shopPermissionService.validateWritable(command.shopId(), command.userId());
    Map<UUID, Long> mediaIds = mediaQueryService.getMediaIds(command.mediaIds());
    Live live = liveCommandService.create(command, mediaIds);
    liveProductService.register(live.getLiveUuid(), command.products(), live.getCreatedAt());
    liveCouponService.register(live.getLiveUuid(), command.couponIds(), live.getCreatedAt());
    LiveStreamResult stream = liveStreamService.create(live.getLiveUuid());
    // common-event 배포 전이라 LiveCreated 이벤트 발행은 보류한다.
    // liveEventPublisher.publishLiveCreated(live.getLiveUuid());
    return LiveCreateResult.of(live, stream);
  }
}
