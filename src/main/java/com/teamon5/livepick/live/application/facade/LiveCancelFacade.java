package com.teamon5.livepick.live.application.facade;

import com.teamon5.livepick.live.application.dto.LiveCancelResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.model.Live;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class LiveCancelFacade {

  private final ShopPermissionService shopPermissionService;
  private final TransactionTemplate transactionTemplate;
  private final LiveCommandService liveCommandService;

  // 권한 확인은 외부 호출이라 트랜잭션 밖에서 먼저 한다. 상태 전이는 버전(@Version)으로 한쪽만 성공한다.
  public LiveCancelResult cancel(UUID shopId, UUID liveUuid, UUID userId) {
    shopPermissionService.validateWritable(shopId, userId);
    Live live = transactionTemplate.execute(status ->
        liveCommandService.cancelBySeller(shopId, liveUuid, userId));
    return LiveCancelResult.from(live);
  }
}
