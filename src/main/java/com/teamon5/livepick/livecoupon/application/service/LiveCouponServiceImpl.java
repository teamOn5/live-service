package com.teamon5.livepick.livecoupon.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.livecoupon.domain.exception.LiveCouponErrorCode;
import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import com.teamon5.livepick.livecoupon.domain.repository.LiveCouponRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveCouponServiceImpl implements LiveCouponService {

  private static final int MAX_COUPONS = 5;

  private final LiveCouponRepository liveCouponRepository;

  @Override
  public void register(UUID liveUuid, List<UUID> couponIds, LocalDateTime createdAt) {
    validateCount(couponIds);
    validateNoDuplicate(couponIds);
    liveCouponRepository.saveAll(IntStream.range(0, couponIds.size())
        .mapToObj(i -> new LiveCoupon(liveUuid, couponIds.get(i), i, createdAt))
        .toList());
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
}
