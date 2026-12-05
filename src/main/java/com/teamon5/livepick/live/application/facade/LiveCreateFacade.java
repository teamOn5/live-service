package com.teamon5.livepick.live.application.facade;

import com.teamon5.livepick.live.application.client.LiveCreateLock;
import com.teamon5.livepick.live.application.dto.LiveCreateCommand;
import com.teamon5.livepick.live.application.dto.LiveCreateCommand.Host;
import com.teamon5.livepick.live.application.dto.LiveCreateResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponService;
import com.teamon5.livepick.liveproduct.application.service.LiveProductService;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import com.teamon5.livepick.media.application.service.MediaQueryService;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class LiveCreateFacade {

  private final ShopPermissionService shopPermissionService;
  private final LiveCreateLock liveCreateLock;
  private final TransactionTemplate transactionTemplate;
  private final MediaQueryService mediaQueryService;
  private final LiveCommandService liveCommandService;
  private final LiveProductService liveProductService;
  private final LiveCouponService liveCouponService;
  private final LiveStreamService liveStreamService;

  // 권한 확인은 외부 호출이라 락 밖에서 먼저 한다. 일정 겹침·개수 제한 검사부터 커밋까지는
  // 같은 쇼핑몰의 다른 생성이 끼어들지 않도록 트랜잭션을 락 안에서 열고 닫는다.
  // 미디어는 파일이 아니라 업로드 완료로 확정된 mediaId만 참조한다.
  public LiveCreateResult create(LiveCreateCommand command) {
    shopPermissionService.validateWritable(command.shopId(), command.userId());
    return liveCreateLock.execute(command.shopId(),
        () -> transactionTemplate.execute(status -> createLive(command)));
  }

  private LiveCreateResult createLive(LiveCreateCommand command) {
    liveCommandService.validateCreatable(command);
    Map<UUID, Long> mediaIds = mediaQueryService.findIdsByMediaIds(referencedMediaIds(command));
    Long thumbnailMediaId = mediaIds.get(command.thumbnailMediaId());
    List<Long> hostProfileMediaIds = command.hosts().stream()
        .map(host -> host.profileMediaId() == null ? null : mediaIds.get(host.profileMediaId()))
        .toList();
    Live live = liveCommandService.create(command, thumbnailMediaId, hostProfileMediaIds);
    liveProductService.register(live.getLiveUuid(), command.products(), live.getCreatedAt());
    liveCouponService.register(live.getLiveUuid(), command.couponIds(), live.getCreatedAt());
    liveStreamService.create(live.getLiveUuid());
    // common-event 배포 전이라 LiveCreated 이벤트 발행은 보류한다.
    // liveEventPublisher.publishLiveCreated(live.getLiveUuid());
    return LiveCreateResult.from(live);
  }

  private static List<UUID> referencedMediaIds(LiveCreateCommand command) {
    return Stream.concat(
            Stream.of(command.thumbnailMediaId()),
            command.hosts().stream().map(Host::profileMediaId))
        .filter(Objects::nonNull)
        .distinct()
        .toList();
  }
}
