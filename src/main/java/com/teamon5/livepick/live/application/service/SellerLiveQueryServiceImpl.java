package com.teamon5.livepick.live.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.client.ShopAuthorizationClient;
import com.teamon5.livepick.live.application.dto.SellerLiveSearchCondition;
import com.teamon5.livepick.live.application.dto.SellerLiveStatusCountCondition;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.infrastructure.mongodb.repository.LiveReadQueryRepository;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SellerLiveQueryServiceImpl implements SellerLiveQueryService {

  private final ShopAuthorizationClient shopAuthorizationClient;
  private final LiveReadQueryRepository liveReadQueryRepository;

  @Override
  public PageResult<LiveReadModel> search(UUID userId, SellerLiveSearchCondition condition) {
    validateShopManager(condition.shopId(), userId);
    return liveReadQueryRepository.findSellerLives(condition);
  }

  @Override
  public Map<LiveStatus, Long> countByStatus(UUID userId,
      SellerLiveStatusCountCondition condition) {
    validateShopManager(condition.shopId(), userId);
    return liveReadQueryRepository.countSellerLivesByStatus(condition);
  }

  private void validateShopManager(UUID shopId, UUID userId) {
    if (!shopAuthorizationClient.isShopManager(shopId, userId)) {
      throw new BusinessException(LiveErrorCode.NOT_SHOP_MANAGER,
          "shopId=" + shopId + ", userId=" + userId);
    }
  }
}
