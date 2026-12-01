package com.teamon5.livepick.live.application.service;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.SellerLiveSearchCondition;
import com.teamon5.livepick.live.domain.model.LiveReadModel;

public interface SellerLiveQueryService {

  PageResult<LiveReadModel> search(SellerLiveSearchCondition condition);
}
