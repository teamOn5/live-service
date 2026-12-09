package com.teamon5.livepick.livecoupon.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.livecoupon.domain.exception.LiveCouponErrorCode;
import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import com.teamon5.livepick.livecoupon.domain.repository.LiveCouponRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveCouponServiceImpl implements LiveCouponService {

  private static final int MAX_COUPONS = 5;
  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  private final LiveCouponRepository liveCouponRepository;

  @Override
  public void register(UUID liveUuid, List<UUID> couponIds, LocalDateTime createdAt) {
    validateCount(couponIds);
    validateNoDuplicate(couponIds);
    liveCouponRepository.saveAll(createCoupons(liveUuid, couponIds, 0, createdAt));
  }

  @Override
  public List<LiveCoupon> add(UUID liveUuid, List<UUID> shopCouponUuids) {
    validateNoDuplicate(shopCouponUuids);
    List<LiveCoupon> linked = liveCouponRepository.findAllByLiveUuid(liveUuid);
    validateNotLinked(linked, shopCouponUuids);
    validateLimit(linked.size() + shopCouponUuids.size());
    List<LiveCoupon> coupons = createCoupons(liveUuid, shopCouponUuids,
        nextDisplayOrder(linked), LocalDateTime.now(LIVE_ZONE));
    liveCouponRepository.saveAll(coupons);
    return coupons;
  }

  @Override
  public List<LiveCoupon> findAll(UUID liveUuid) {
    return liveCouponRepository.findAllByLiveUuid(liveUuid);
  }

  @Override
  public void remove(UUID liveUuid, UUID shopCouponUuid) {
    LiveCoupon coupon = liveCouponRepository.findByLiveUuidAndShopCouponUuid(liveUuid,
            shopCouponUuid)
        .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
    liveCouponRepository.delete(coupon);
  }

  private void validateCount(List<UUID> couponIds) {
    if (couponIds.size() > MAX_COUPONS) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT);
    }
  }

  private void validateNoDuplicate(List<UUID> couponIds) {
    if (couponIds.stream().distinct().count() != couponIds.size()) {
      throw new BusinessException(LiveCouponErrorCode.DUPLICATE_LIVE_COUPON);
    }
  }

  private void validateNotLinked(List<LiveCoupon> linked, List<UUID> shopCouponUuids) {
    if (linked.stream().anyMatch(c -> shopCouponUuids.contains(c.getShopCouponUuid()))) {
      throw new BusinessException(LiveErrorCode.DUPLICATE_LIVE_ITEM);
    }
  }

  private void validateLimit(int total) {
    if (total > MAX_COUPONS) {
      throw new BusinessException(LiveCouponErrorCode.LIVE_COUPON_LIMIT_EXCEEDED);
    }
  }

  // 중간 쿠폰이 삭제되면 개수와 마지막 순서가 달라지므로 개수가 아니라 최대 순서 다음부터 매긴다.
  private int nextDisplayOrder(List<LiveCoupon> linked) {
    return linked.stream()
        .mapToInt(LiveCoupon::getDisplayOrder)
        .max()
        .orElse(-1) + 1;
  }

  private List<LiveCoupon> createCoupons(UUID liveUuid, List<UUID> shopCouponUuids,
      int firstOrder, LocalDateTime updatedAt) {
    return IntStream.range(0, shopCouponUuids.size())
        .mapToObj(i -> new LiveCoupon(liveUuid, shopCouponUuids.get(i), firstOrder + i,
            updatedAt))
        .toList();
  }
}
