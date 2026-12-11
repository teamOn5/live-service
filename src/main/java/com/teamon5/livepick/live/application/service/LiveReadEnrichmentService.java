package com.teamon5.livepick.live.application.service;

import com.teamon5.livepick.live.domain.model.LiveReadModel;

public interface LiveReadEnrichmentService {

  // 쇼핑몰·쿠폰 상세를 채운다. 실패하면 PENDING으로 두고, 최대 횟수를 넘으면 FAILED로 둔다.
  LiveReadModel enrich(LiveReadModel live);

  void retryPending(int limit);
}
