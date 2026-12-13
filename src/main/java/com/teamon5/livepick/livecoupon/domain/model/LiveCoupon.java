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
  private final UUID shopCouponUuid;
  private Integer unlockViewerCount;
  private LocalDateTime unlockedAt;
  private final int displayOrder;
  private final LocalDateTime updatedAt;

  // 공개 조건은 쿠폰 서비스에 설정된 값이라 생성 시점에는 알 수 없다.
  public LiveCoupon(UUID liveUuid, UUID shopCouponUuid, int displayOrder,
      LocalDateTime updatedAt) {
    if (displayOrder < 0) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT);
    }
    this.liveUuid = Objects.requireNonNull(liveUuid);
    this.shopCouponUuid = Objects.requireNonNull(shopCouponUuid);
    this.displayOrder = displayOrder;
    this.updatedAt = Objects.requireNonNull(updatedAt);
  }

  public static LiveCoupon restore(Long id, UUID liveUuid, UUID shopCouponUuid,
      Integer unlockViewerCount, LocalDateTime unlockedAt, int displayOrder,
      LocalDateTime updatedAt) {
    if (unlockViewerCount != null && unlockViewerCount < 0) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT);
    }
    LiveCoupon coupon = new LiveCoupon(liveUuid, shopCouponUuid, displayOrder, updatedAt);
    coupon.id = id;
    coupon.unlockViewerCount = unlockViewerCount;
    coupon.unlockedAt = unlockedAt;
    return coupon;
  }

  public void recordUnlockViewerCount(int unlockViewerCount) {
    if (unlockViewerCount < 0) {
      throw new BusinessException(CommonErrorCode.INVALID_INPUT);
    }
    this.unlockViewerCount = unlockViewerCount;
  }

  public void unlock(LocalDateTime at) {
    this.unlockedAt = Objects.requireNonNull(at);
  }

  public boolean isLocked() {
    return unlockedAt == null;
  }
}
