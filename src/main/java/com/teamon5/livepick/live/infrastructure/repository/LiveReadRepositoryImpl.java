package com.teamon5.livepick.live.infrastructure.repository;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveSort;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.SellerLiveSort;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import com.teamon5.livepick.live.infrastructure.mongodb.mapper.LiveReadDocumentMapper;
import com.teamon5.livepick.live.infrastructure.mongodb.repository.LiveReadQueryRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LiveReadRepositoryImpl implements LiveReadRepository {

  private final LiveReadQueryRepository liveReadQueryRepository;

  @Override
  public Optional<LiveReadModel> findById(UUID liveUuid) {
    return liveReadQueryRepository.findById(liveUuid).map(LiveReadDocumentMapper::toDomain);
  }

  @Override
  public void save(LiveReadModel live) {
    liveReadQueryRepository.save(LiveReadDocumentMapper.toDocument(live));
  }

  @Override
  public List<LiveReadModel> findPendingEnrichment(int limit) {
    return liveReadQueryRepository.findPendingEnrichment(limit).stream()
        .map(LiveReadDocumentMapper::toDomain)
        .toList();
  }

  @Override
  public PageResult<LiveReadModel> findSellerLives(UUID shopId, List<LiveStatus> statuses,
      LiveCategory category, String keyword, SellerLiveSort sort, int page, int size) {
    return liveReadQueryRepository.findSellerLives(shopId, statuses, category, keyword, sort,
        page, size);
  }

  @Override
  public Map<LiveStatus, Long> countSellerLivesByStatus(UUID shopId, LiveCategory category,
      String keyword) {
    return liveReadQueryRepository.countSellerLivesByStatus(shopId, category, keyword);
  }

  @Override
  public PageResult<LiveReadModel> findViewerLives(List<LiveStatus> statuses,
      LiveCategory category, String keyword, Collection<UUID> liveUuids, LiveSort sort, int page,
      int size) {
    return liveReadQueryRepository.findViewerLives(statuses, category, keyword, liveUuids, sort,
        page, size);
  }

  @Override
  public Map<LiveStatus, Long> countViewerLivesByStatus(LiveCategory category, String keyword,
      Collection<UUID> liveUuids) {
    return liveReadQueryRepository.countViewerLivesByStatus(category, keyword, liveUuids);
  }
}
