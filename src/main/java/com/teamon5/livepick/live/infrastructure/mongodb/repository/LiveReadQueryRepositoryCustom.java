package com.teamon5.livepick.live.infrastructure.mongodb.repository;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.SellerLiveSearchCondition;
import com.teamon5.livepick.live.application.dto.SellerLiveStatusCountCondition;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import java.util.Map;

public interface LiveReadQueryRepositoryCustom {

  PageResult<LiveReadModel> findSellerLives(SellerLiveSearchCondition condition);

  Map<LiveStatus, Long> countSellerLivesByStatus(SellerLiveStatusCountCondition condition);
}
