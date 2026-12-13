package com.teamon5.livepick.live.application.service;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.SellerLiveDetailResult;
import com.teamon5.livepick.live.application.dto.SellerLiveSearchCondition;
import com.teamon5.livepick.live.application.dto.SellerLiveStatusCountCondition;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import java.util.Map;
import java.util.UUID;

public interface SellerLiveQueryService {

  PageResult<LiveReadModel> search(SellerLiveSearchCondition condition);

  Map<LiveStatus, Long> countByStatus(SellerLiveStatusCountCondition condition);

  SellerLiveDetailResult getDetail(UUID shopId, UUID liveUuid);
}
