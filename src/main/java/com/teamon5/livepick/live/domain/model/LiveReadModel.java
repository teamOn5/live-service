package com.teamon5.livepick.live.domain.model;

import com.teamon5.livepick.live.domain.enums.LiveCancelReason;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.ShopStatus;
import com.teamon5.livepick.livecoupon.domain.enums.DiscountType;
import com.teamon5.livepick.liveproduct.domain.enums.StockStatus;
import com.teamon5.livepick.livereplay.domain.enums.ReplayStatus;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record LiveReadModel(
    UUID liveUuid,
    LiveStatus status,
    LiveEndReason endReason,
    LiveCancelReason cancelReason,
    String title,
    String description,
    MediaImage thumbnail,
    LiveCategory category,
    List<String> hashtags,
    Instant scheduledStartAt,
    Instant scheduledEndAt,
    Instant autoCancelAt,
    Instant startedAt,
    Instant endedAt,
    Instant canceledAt,
    Shop shop,
    List<Host> hosts,
    List<Product> products,
    List<Coupon> coupons,
    boolean hasCoupon,
    boolean chatEnabled,
    String chatChannel,
    String playbackUrl,
    Notice notice,
    Replay replay,
    Stats stats,
    long viewerCount,
    long reservationCount,
    boolean deleted,
    long version,
    String lastEventId,
    Instant createdAt,
    Instant updatedAt) {

  public LiveReadModel started(Instant startedAt, String eventId, Instant occurredAt) {
    return new LiveReadModel(liveUuid, LiveStatus.RUNNING, endReason, cancelReason, title,
        description, thumbnail, category, hashtags, scheduledStartAt, scheduledEndAt,
        autoCancelAt, startedAt, endedAt, canceledAt, shop, hosts, products, coupons, hasCoupon,
        chatEnabled, chatChannel, playbackUrl, notice, replay, stats, viewerCount,
        reservationCount, deleted, version, eventId, createdAt, occurredAt);
  }

  public LiveReadModel ended(LiveEndReason reason, Instant endedAt, String eventId,
      Instant occurredAt) {
    return new LiveReadModel(liveUuid, LiveStatus.TERMINATED, reason, cancelReason, title,
        description, thumbnail, category, hashtags, scheduledStartAt, scheduledEndAt,
        autoCancelAt, startedAt, endedAt, canceledAt, shop, hosts, products, coupons, hasCoupon,
        chatEnabled, chatChannel, playbackUrl, notice, replay, stats, viewerCount,
        reservationCount, deleted, version, eventId, createdAt, occurredAt);
  }

  public boolean onAir() {
    return status == LiveStatus.RUNNING || status == LiveStatus.PAUSED;
  }

  public Long maxCouponDiscountAmount() {
    if (coupons == null) {
      return null;
    }
    return coupons.stream()
        .filter(Coupon::unlocked)
        .map(Coupon::discountAmount)
        .filter(Objects::nonNull)
        .max(Long::compare)
        .orElse(null);
  }

  public record MediaImage(UUID mediaUuid, String url) {}

  public record Shop(UUID shopUuid, String name, String logoUrl, ShopStatus status) {}

  public record Host(String nickname, MediaImage profileImage, int displayOrder) {}

  public record Product(
      UUID productUuid,
      UUID productOptionUuid,
      String productName,
      String optionName,
      String imageUrl,
      long price,
      int discountRate,
      long salePrice,
      StockStatus stockStatus,
      int displayOrder) {}

  public record Coupon(
      UUID couponUuid,
      String name,
      DiscountType discountType,
      long discountValue,
      Long maxDiscountAmount,
      long minOrderAmount,
      Instant validUntil,
      int unlockViewerCount,
      boolean unlocked,
      Instant unlockedAt) {

    public Long discountAmount() {
      if (discountType == DiscountType.PERCENT) {
        return maxDiscountAmount;
      }
      return discountValue;
    }
  }

  public record Notice(String content, Instant updatedAt) {}

  public record Replay(ReplayStatus status, String videoUrl, Integer durationSec) {}

  public record Stats(Integer peakViewers, Integer uniqueViewers) {}
}
