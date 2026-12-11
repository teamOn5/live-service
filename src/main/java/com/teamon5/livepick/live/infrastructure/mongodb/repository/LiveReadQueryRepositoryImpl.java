package com.teamon5.livepick.live.infrastructure.mongodb.repository;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.domain.enums.EnrichmentStatus;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveSort;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.SellerLiveSort;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.infrastructure.mongodb.document.LiveReadDocument;
import com.teamon5.livepick.live.infrastructure.mongodb.mapper.LiveReadDocumentMapper;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

@RequiredArgsConstructor
class LiveReadQueryRepositoryImpl implements LiveReadQueryRepositoryCustom {

  private final MongoTemplate mongoTemplate;

  // 보강 필드가 없던 기존 문서는 완료된 것으로 보므로 PENDING만 고른다. 오래 기다린 순서로 가져온다.
  @Override
  public List<LiveReadDocument> findPendingEnrichment(int limit) {
    Query query = new Query(Criteria.where("enrichmentStatus").is(EnrichmentStatus.PENDING))
        .with(Sort.by(Direction.ASC, "updatedAt", "liveUuid"))
        .limit(limit);
    return mongoTemplate.find(query, LiveReadDocument.class);
  }

  @Override
  public PageResult<LiveReadModel> findSellerLives(UUID shopId, List<LiveStatus> statuses,
      LiveCategory category, String keyword, SellerLiveSort sort, int page, int size) {
    Criteria criteria = sellerLiveCriteria(shopId, statuses, category, keyword);
    return findPage(criteria, sort(sort), page, size);
  }

  @Override
  public Map<LiveStatus, Long> countSellerLivesByStatus(UUID shopId, LiveCategory category,
      String keyword) {
    return countByStatus(sellerLiveCriteria(shopId, List.of(), category, keyword));
  }

  @Override
  public PageResult<LiveReadModel> findViewerLives(List<LiveStatus> statuses,
      LiveCategory category, String keyword, Collection<UUID> liveUuids, LiveSort sort, int page,
      int size) {
    Criteria criteria = viewerLiveCriteria(statuses, category, keyword, liveUuids);
    return findPage(criteria, sort(sort), page, size);
  }

  @Override
  public Map<LiveStatus, Long> countViewerLivesByStatus(LiveCategory category, String keyword,
      Collection<UUID> liveUuids) {
    return countByStatus(viewerLiveCriteria(List.of(), category, keyword, liveUuids));
  }

  private PageResult<LiveReadModel> findPage(Criteria criteria, Sort sort, int page, int size) {
    Query query = new Query(criteria).with(PageRequest.of(page, size, sort));
    List<LiveReadModel> lives = mongoTemplate.find(query, LiveReadDocument.class).stream()
        .map(LiveReadDocumentMapper::toDomain)
        .toList();
    long total = mongoTemplate.count(new Query(criteria), LiveReadDocument.class);
    return PageResult.of(lives, page, size, total);
  }

  private Map<LiveStatus, Long> countByStatus(Criteria criteria) {
    Aggregation aggregation = Aggregation.newAggregation(
        Aggregation.match(criteria),
        Aggregation.group("status").count().as("count"));
    Map<LiveStatus, Long> counts = new EnumMap<>(LiveStatus.class);
    mongoTemplate.aggregate(aggregation, LiveReadDocument.class, Document.class)
        .forEach(result -> counts.put(LiveStatus.valueOf(result.getString("_id")),
            ((Number) result.get("count")).longValue()));
    return counts;
  }

  private Criteria sellerLiveCriteria(UUID shopId, List<LiveStatus> statuses,
      LiveCategory category, String keyword) {
    List<Criteria> filters = new ArrayList<>();
    filters.add(Criteria.where("shop.shopUuid").is(shopId));
    addCommonFilters(filters, statuses, category, keyword);
    return new Criteria().andOperator(filters);
  }

  private Criteria viewerLiveCriteria(List<LiveStatus> statuses, LiveCategory category,
      String keyword, Collection<UUID> liveUuids) {
    List<Criteria> filters = new ArrayList<>();
    filters.add(Criteria.where("status").ne(LiveStatus.CANCELED));
    if (liveUuids != null) {
      filters.add(Criteria.where("liveUuid").in(liveUuids));
    }
    addCommonFilters(filters, statuses, category, keyword);
    return new Criteria().andOperator(filters);
  }

  private void addCommonFilters(List<Criteria> filters, List<LiveStatus> statuses,
      LiveCategory category, String keyword) {
    filters.add(Criteria.where("deleted").is(false));
    if (!statuses.isEmpty()) {
      filters.add(Criteria.where("status").in(statuses));
    }
    if (category != null) {
      filters.add(Criteria.where("category").is(category));
    }
    if (keyword != null) {
      filters.add(Criteria.where("title").regex(Pattern.quote(keyword), "i"));
    }
  }

  private Sort sort(SellerLiveSort sort) {
    if (sort == SellerLiveSort.SCHEDULED) {
      return Sort.by(Direction.ASC, "scheduledStartAt", "liveUuid");
    }
    return Sort.by(Direction.DESC, "createdAt", "liveUuid");
  }

  private Sort sort(LiveSort sort) {
    if (sort == LiveSort.SCHEDULED) {
      return Sort.by(Direction.ASC, "scheduledStartAt", "liveUuid");
    }
    return Sort.by(Direction.DESC, "createdAt", "liveUuid");
  }
}
