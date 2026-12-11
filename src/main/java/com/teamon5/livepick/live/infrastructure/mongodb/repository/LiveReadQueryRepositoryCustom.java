package com.teamon5.livepick.live.infrastructure.mongodb.repository;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveSort;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.SellerLiveSort;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.infrastructure.mongodb.document.LiveReadDocument;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface LiveReadQueryRepositoryCustom {

  List<LiveReadDocument> findPendingEnrichment(int limit);

  PageResult<LiveReadModel> findSellerLives(UUID shopId, List<LiveStatus> statuses,
      LiveCategory category, String keyword, SellerLiveSort sort, int page, int size);

  Map<LiveStatus, Long> countSellerLivesByStatus(UUID shopId, LiveCategory category,
      String keyword);

  PageResult<LiveReadModel> findViewerLives(List<LiveStatus> statuses, LiveCategory category,
      String keyword, Collection<UUID> liveUuids, LiveSort sort, int page, int size);

  Map<LiveStatus, Long> countViewerLivesByStatus(LiveCategory category, String keyword,
      Collection<UUID> liveUuids);
}
