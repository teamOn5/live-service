package com.teamon5.livepick.livecoupon.domain.model;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

@Getter
public class LiveCoupon {

  private Long id;
  private final UUID liveUuid;
  private final UUID couponId;
  private Integer unlockViewerCount;
  private LocalDateTime unlockedAt;
  private final int displayOrder;
  private final LocalDateTime createdAt;

  // 공개 조건은 쿠폰 서비스에 설정된 값이라 생성 시점에는 알 수 없다.
  public LiveCoupon(UUID liveUuid, UUID couponId, int displayOrder, LocalDateTime createdAt) {
    if (displayOrder < 0) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT);
    }
    this.liveUuid = Objects.requireNonNull(liveUuid);
    this.couponId = Objects.requireNonNull(couponId);
    this.displayOrder = displayOrder;
    this.createdAt = Objects.requireNonNull(createdAt);
  }

  public static LiveCoupon restore(Long id, UUID liveUuid, UUID couponId,
      Integer unlockViewerCount, LocalDateTime unlockedAt, int displayOrder,
      LocalDateTime createdAt) {
    if (unlockViewerCount != null && unlockViewerCount < 0) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT);
    }
    LiveCoupon coupon = new LiveCoupon(liveUuid, couponId, displayOrder, createdAt);
    coupon.id = id;
    coupon.unlockViewerCount = unlockViewerCount;
    coupon.unlockedAt = unlockedAt;
    return coupon;
  }
}
