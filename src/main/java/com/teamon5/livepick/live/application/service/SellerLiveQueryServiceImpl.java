package com.teamon5.livepick.live.application.service;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.SellerLiveSearchCondition;
import com.teamon5.livepick.live.application.dto.SellerLiveStatusCountCondition;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.infrastructure.mongodb.repository.LiveReadQueryRepository;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SellerLiveQueryServiceImpl implements SellerLiveQueryService {

  private final LiveReadQueryRepository liveReadQueryRepository;

  @Override
  public PageResult<LiveReadModel> search(SellerLiveSearchCondition condition) {
    return liveReadQueryRepository.findSellerLives(condition.shopId(), condition.statuses(),
        condition.category(), condition.keyword(), condition.sort(), condition.page(),
        condition.size());
  }

  @Override
  public Map<LiveStatus, Long> countByStatus(SellerLiveStatusCountCondition condition) {
    return liveReadQueryRepository.countSellerLivesByStatus(condition.shopId(),
        condition.category(), condition.keyword());
  }
}
