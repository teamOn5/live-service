package com.teamon5.livepick.livecoupon.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.livecoupon.application.client.CouponIssueClient;
import com.teamon5.livepick.livecoupon.application.dto.CouponClaimResult;
import com.teamon5.livepick.livecoupon.domain.enums.ClaimStatus;
import com.teamon5.livepick.livecoupon.domain.exception.LiveCouponErrorCode;
import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveCouponClaimServiceImpl implements LiveCouponClaimService {

  private final LiveQueryService liveQueryService;
  private final LiveCouponService liveCouponService;
  private final CouponIssueClient couponIssueClient;

  @Override
  public List<CouponClaimResult> claim(UUID liveUuid, UUID userId, List<UUID> couponIds) {
    requireOnAir(liveUuid);
    return findTargets(liveUuid, couponIds).stream()
        .map(coupon -> claimOne(liveUuid, userId, coupon))
        .toList();
  }

  private void requireOnAir(UUID liveUuid) {
    if (!liveQueryService.getStatus(liveUuid).isOnAir()) {
      throw new BusinessException(LiveCouponErrorCode.LIVE_COUPON_CLAIM_NOT_ON_AIR);
    }
  }

  // 목록을 비우면 공개된 쿠폰 전부를 받고, 잠긴 쿠폰은 결과에서 뺀다.
  private List<LiveCoupon> findTargets(UUID liveUuid, List<UUID> couponIds) {
    List<LiveCoupon> linked = liveCouponService.findAll(liveUuid);
    if (couponIds == null || couponIds.isEmpty()) {
      return linked.stream()
          .filter(coupon -> coupon.getUnlockedAt() != null)
          .toList();
    }
    return couponIds.stream()
        .map(couponId -> findLinked(linked, couponId))
        .toList();
  }

  private LiveCoupon findLinked(List<LiveCoupon> linked, UUID couponId) {
    return linked.stream()
        .filter(coupon -> coupon.getShopCouponUuid().equals(couponId))
        .findFirst()
        .orElseThrow(() -> new BusinessException(LiveCouponErrorCode.LIVE_COUPON_NOT_LINKED));
  }

  private CouponClaimResult claimOne(UUID liveUuid, UUID userId, LiveCoupon coupon) {
    UUID shopCouponUuid = coupon.getShopCouponUuid();
    if (coupon.getUnlockedAt() == null) {
      return new CouponClaimResult(shopCouponUuid, ClaimStatus.LOCKED);
    }
    ClaimStatus status = couponIssueClient.issue(
        requestId(liveUuid, userId, shopCouponUuid), shopCouponUuid, userId, liveUuid);
    return new CouponClaimResult(shopCouponUuid, status);
  }

  // 타임아웃으로 재시도해도 쿠폰 서비스가 같은 요청으로 알아보도록 조합에서 항상 같은 값을 만든다.
  private UUID requestId(UUID liveUuid, UUID userId, UUID shopCouponUuid) {
    return UUID.nameUUIDFromBytes(
        (liveUuid + ":" + userId + ":" + shopCouponUuid).getBytes(StandardCharsets.UTF_8));
  }
}
