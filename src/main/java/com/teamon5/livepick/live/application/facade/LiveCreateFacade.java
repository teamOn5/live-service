package com.teamon5.livepick.live.application.facade;

import com.teamon5.livepick.live.application.client.LiveCreateLock;
import com.teamon5.livepick.live.application.dto.LiveCreateCommand;
import com.teamon5.livepick.live.application.dto.LiveCreateResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponService;
import com.teamon5.livepick.liveproduct.application.service.LiveProductService;
import com.teamon5.livepick.livestream.application.dto.LiveStreamResult;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import com.teamon5.livepick.media.application.service.MediaCommandService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class LiveCreateFacade {

  private final ShopPermissionService shopPermissionService;
  private final LiveCreateLock liveCreateLock;
  private final TransactionTemplate transactionTemplate;
  private final MediaCommandService mediaCommandService;
  private final LiveCommandService liveCommandService;
  private final LiveProductService liveProductService;
  private final LiveCouponService liveCouponService;
  private final LiveStreamService liveStreamService;

  // 권한 확인은 외부 호출이라 락 밖에서 먼저 한다. 일정 겹침·개수 제한 검사부터 커밋까지는
  // 같은 쇼핑몰의 다른 생성이 끼어들지 않도록 트랜잭션을 락 안에서 열고 닫는다.
  // 이미지는 검사를 통과한 뒤에 올리고, 커밋되지 않으면 미디어 Service가 올린 파일을 지운다.
  public LiveCreateResult create(LiveCreateCommand command) {
    shopPermissionService.validateWritable(command.shopId(), command.userId());
    return liveCreateLock.execute(command.shopId(),
        () -> transactionTemplate.execute(status -> createLive(command)));
  }

  private LiveCreateResult createLive(LiveCreateCommand command) {
    liveCommandService.validateCreatable(command);
    Long thumbnailMediaId = mediaCommandService.createImages(List.of(command.thumbnail())).get(0);
    List<Long> hostProfileMediaIds = mediaCommandService.createImages(command.hostProfileImages());
    Live live = liveCommandService.create(command, thumbnailMediaId, hostProfileMediaIds);
    liveProductService.register(live.getLiveUuid(), command.products(), live.getCreatedAt());
    liveCouponService.register(live.getLiveUuid(), command.couponIds(), live.getCreatedAt());
    LiveStreamResult stream = liveStreamService.create(live.getLiveUuid());
    // common-event 배포 전이라 LiveCreated 이벤트 발행은 보류한다.
    // liveEventPublisher.publishLiveCreated(live.getLiveUuid());
    return LiveCreateResult.of(live, stream);
  }
}
