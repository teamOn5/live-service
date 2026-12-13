package com.teamon5.livepick.live.application.facade;

import com.teamon5.livepick.live.application.dto.LiveUpdateCommand;
import com.teamon5.livepick.live.application.dto.LiveUpdateCommand.Host;
import com.teamon5.livepick.live.application.dto.LiveUpdateResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.media.application.service.MediaQueryService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class LiveUpdateFacade {

  private final ShopPermissionService shopPermissionService;
  private final TransactionTemplate transactionTemplate;
  private final MediaQueryService mediaQueryService;
  private final LiveCommandService liveCommandService;

  // 권한 확인은 외부 호출이라 트랜잭션 밖에서 먼저 한다. 읽기·검사·저장은 한 트랜잭션에서 하고,
  // 버전(@Version) 충돌로 같은 방송의 동시 수정 중 하나만 저장되게 한다.
  public LiveUpdateResult update(LiveUpdateCommand command) {
    shopPermissionService.validateWritable(command.shopId(), command.userId());
    Map<UUID, Long> mediaIds = mediaQueryService.findIdsByMediaIds(referencedMediaIds(command));
    Long thumbnailMediaId = toMediaId(mediaIds, command.thumbnailMediaId());
    List<Long> hostProfileMediaIds = command.hosts() == null
        ? null
        : command.hosts().stream()
            .map(host -> toMediaId(mediaIds, host.profileMediaId()))
            .toList();
    Live live = transactionTemplate.execute(status -> liveCommandService.update(command,
        thumbnailMediaId, hostProfileMediaIds));
    return LiveUpdateResult.from(live);
  }

  private static Long toMediaId(Map<UUID, Long> mediaIds, UUID mediaId) {
    return mediaId == null ? null : mediaIds.get(mediaId);
  }

  private static List<UUID> referencedMediaIds(LiveUpdateCommand command) {
    List<UUID> ids = new ArrayList<>();
    if (command.thumbnailMediaId() != null) {
      ids.add(command.thumbnailMediaId());
    }
    if (command.hosts() != null) {
      command.hosts().stream()
          .map(Host::profileMediaId)
          .filter(Objects::nonNull)
          .forEach(ids::add);
    }
    return ids.stream().distinct().toList();
  }
}
