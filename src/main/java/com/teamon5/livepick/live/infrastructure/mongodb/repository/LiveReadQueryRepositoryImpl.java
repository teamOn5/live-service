package com.teamon5.livepick.live.infrastructure.mongodb.repository;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.SellerLiveSort;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.infrastructure.mongodb.document.LiveReadDocument;
import com.teamon5.livepick.live.infrastructure.mongodb.mapper.LiveReadDocumentMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

@RequiredArgsConstructor
class LiveReadQueryRepositoryImpl implements LiveReadQueryRepositoryCustom {

  private final MongoTemplate mongoTemplate;

  @Override
  public PageResult<LiveReadModel> findSellerLives(UUID shopId, List<LiveStatus> statuses,
      LiveCategory category, String keyword, SellerLiveSort sort, int page, int size) {
    Criteria criteria = sellerLiveCriteria(shopId, statuses, category, keyword);
    Query query = new Query(criteria).with(PageRequest.of(page, size, sort(sort)));
    List<LiveReadModel> lives = mongoTemplate.find(query, LiveReadDocument.class).stream()
        .map(LiveReadDocumentMapper::toDomain)
        .toList();
    long total = mongoTemplate.count(new Query(criteria), LiveReadDocument.class);
    return PageResult.of(lives, page, size, total);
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
