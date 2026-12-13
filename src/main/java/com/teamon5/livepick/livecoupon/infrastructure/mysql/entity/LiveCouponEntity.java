package com.teamon5.livepick.livecoupon.infrastructure.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "live_coupons",
    uniqueConstraints = @UniqueConstraint(columnNames = {"live_uuid", "shop_coupon_uuid"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LiveCouponEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "live_uuid", nullable = false, length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "shop_coupon_uuid", nullable = false, length = 36)
  private UUID shopCouponUuid;

  @Column(name = "unlock_viewer_count")
  private Integer unlockViewerCount;

  @Column(name = "unlocked_at")
  private LocalDateTime unlockedAt;

  @Column(name = "display_order", nullable = false)
  private int displayOrder;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public LiveCouponEntity(Long id, UUID liveUuid, UUID shopCouponUuid, Integer unlockViewerCount,
      LocalDateTime unlockedAt, int displayOrder, LocalDateTime updatedAt) {
    this.id = id;
    this.liveUuid = liveUuid;
    this.shopCouponUuid = shopCouponUuid;
    this.unlockViewerCount = unlockViewerCount;
    this.unlockedAt = unlockedAt;
    this.displayOrder = displayOrder;
    this.updatedAt = updatedAt;
  }
}
