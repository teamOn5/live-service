package com.teamon5.livepick.live.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.SellerLiveDetailResult;
import com.teamon5.livepick.live.application.dto.SellerLiveSearchCondition;
import com.teamon5.livepick.live.application.dto.SellerLiveStatusCountCondition;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponService;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SellerLiveQueryServiceImpl implements SellerLiveQueryService {

  private final LiveReadRepository liveReadRepository;
  private final LiveStreamService liveStreamService;
  private final LiveCouponService liveCouponService;

  @Override
  public PageResult<LiveReadModel> search(SellerLiveSearchCondition condition) {
    return liveReadRepository.findSellerLives(condition.shopId(), condition.statuses(),
        condition.category(), condition.keyword(), condition.sort(), condition.page(),
        condition.size());
  }

  @Override
  public Map<LiveStatus, Long> countByStatus(SellerLiveStatusCountCondition condition) {
    return liveReadRepository.countSellerLivesByStatus(condition.shopId(),
        condition.category(), condition.keyword());
  }

  // 다른 쇼핑몰의 라이브는 존재 여부를 드러내지 않도록 없는 라이브와 같은 404로 응답한다.
  @Override
  public SellerLiveDetailResult getDetail(UUID shopId, UUID liveUuid) {
    LiveReadModel live = liveReadRepository.findById(liveUuid)
        .filter(found -> !found.deleted())
        .filter(found -> found.shop() != null && shopId.equals(found.shop().shopUuid()))
        .orElseThrow(() -> new BusinessException(LiveErrorCode.LIVE_NOT_FOUND))
        .withCouponUnlocks(liveCouponService.findUnlockedAtByShopCoupon(liveUuid));
    return new SellerLiveDetailResult(live,
        liveStreamService.previewPlaybackUrl(liveUuid, live.status()));
  }
}
