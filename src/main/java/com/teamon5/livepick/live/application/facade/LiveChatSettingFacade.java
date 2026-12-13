package com.teamon5.livepick.live.application.facade;

import com.teamon5.livepick.live.application.dto.LiveChatSettingResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.livestream.application.client.LiveRealtimePublisher;
import com.teamon5.livepick.livestream.domain.enums.LiveRealtimeAudience;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class LiveChatSettingFacade {

  private static final String CHAT_SETTING_CHANGED = "CHAT_SETTING_CHANGED";

  private final ShopPermissionService shopPermissionService;
  private final TransactionTemplate transactionTemplate;
  private final LiveCommandService liveCommandService;
  private final LiveRealtimePublisher liveRealtimePublisher;

  // 권한 확인은 외부 호출이라 트랜잭션 밖에서 먼저 한다.
  // 방송 대기 중(CREATED)에는 시청자 화면이 없으므로 알리지 않고, 방송 중(RUNNING·PAUSED)에만 커밋 뒤에 알린다.
  public LiveChatSettingResult changeChatEnabled(UUID shopId, UUID liveUuid, UUID userId,
      boolean chatEnabled) {
    shopPermissionService.validateWritable(shopId, userId);
    Live live = transactionTemplate.execute(status ->
        liveCommandService.changeChatEnabled(shopId, liveUuid, chatEnabled));
    if (live.getStatus().isOnAir()) {
      liveRealtimePublisher.publish(liveUuid, LiveRealtimeAudience.VIEWERS,
          CHAT_SETTING_CHANGED, Map.of("chat_enabled", chatEnabled));
    }
    return LiveChatSettingResult.from(live);
  }
}
