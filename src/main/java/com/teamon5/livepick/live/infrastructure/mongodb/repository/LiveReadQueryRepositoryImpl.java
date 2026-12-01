package com.teamon5.livepick.live.infrastructure.mongodb.repository;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.SellerLiveSearchCondition;
import com.teamon5.livepick.live.application.dto.SellerLiveStatusCountCondition;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.SellerLiveSort;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.infrastructure.mongodb.document.LiveReadDocument;
import com.teamon5.livepick.live.infrastructure.mongodb.mapper.LiveReadDocumentMapper;
import java.util.ArrayList;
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

  @Override
  public PageResult<LiveReadModel> findSellerLives(SellerLiveSearchCondition condition) {
    Criteria criteria = sellerLiveCriteria(condition.shopId(), condition.statuses(),
        condition.category(), condition.keyword());
    Query query = new Query(criteria)
        .with(PageRequest.of(condition.page(), condition.size(), sort(condition.sort())));
    List<LiveReadModel> lives = mongoTemplate.find(query, LiveReadDocument.class).stream()
        .map(LiveReadDocumentMapper::toDomain)
        .toList();
    long total = mongoTemplate.count(new Query(criteria), LiveReadDocument.class);
    return PageResult.of(lives, condition.page(), condition.size(), total);
  }

  @Override
  public Map<LiveStatus, Long> countSellerLivesByStatus(
      SellerLiveStatusCountCondition condition) {
    Aggregation aggregation = Aggregation.newAggregation(
        Aggregation.match(sellerLiveCriteria(condition.shopId(), List.of(),
            condition.category(), condition.keyword())),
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
    return new Criteria().andOperator(filters);
  }

  private Sort sort(SellerLiveSort sort) {
    if (sort == SellerLiveSort.SCHEDULED) {
      return Sort.by(Direction.ASC, "scheduledStartAt", "liveUuid");
    }
    return Sort.by(Direction.DESC, "createdAt", "liveUuid");
  }
}
