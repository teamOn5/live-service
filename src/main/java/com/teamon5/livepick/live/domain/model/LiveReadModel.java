package com.teamon5.livepick.live.domain.model;

import com.teamon5.livepick.live.domain.enums.LiveCancelReason;
import com.teamon5.livepick.live.domain.enums.EnrichmentStatus;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.ShopStatus;
import com.teamon5.livepick.livecoupon.domain.enums.DiscountType;
import com.teamon5.livepick.livereplay.domain.enums.ReplayStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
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
    Instant updatedAt,
    EnrichmentStatus enrichmentStatus,
    int enrichmentAttempts) {

  // 보강 상태가 없던 기존 읽기 모델은 이미 채워진 것으로 본다.
  public LiveReadModel(UUID liveUuid, LiveStatus status, LiveEndReason endReason,
      LiveCancelReason cancelReason, String title, String description, MediaImage thumbnail,
      LiveCategory category, List<String> hashtags, Instant scheduledStartAt,
      Instant scheduledEndAt, Instant autoCancelAt, Instant startedAt, Instant endedAt,
      Instant canceledAt, Shop shop, List<Host> hosts, List<Product> products,
      List<Coupon> coupons, boolean hasCoupon, boolean chatEnabled, String chatChannel,
      String playbackUrl, Notice notice, Replay replay, Stats stats, long viewerCount,
      long reservationCount, boolean deleted, long version, String lastEventId,
      Instant createdAt, Instant updatedAt) {
    this(liveUuid, status, endReason, cancelReason, title, description, thumbnail, category,
        hashtags, scheduledStartAt, scheduledEndAt, autoCancelAt, startedAt, endedAt, canceledAt,
        shop, hosts, products, coupons, hasCoupon, chatEnabled, chatChannel, playbackUrl, notice,
        replay, stats, viewerCount, reservationCount, deleted, version, lastEventId, createdAt,
        updatedAt, EnrichmentStatus.COMPLETED, 0);
  }

  public LiveReadModel started(Instant startedAt, String eventId, Instant occurredAt) {
    return new LiveReadModel(liveUuid, LiveStatus.RUNNING, endReason, cancelReason, title,
        description, thumbnail, category, hashtags, scheduledStartAt, scheduledEndAt,
        autoCancelAt, startedAt, endedAt, canceledAt, shop, hosts, products, coupons, hasCoupon,
        chatEnabled, chatChannel, playbackUrl, notice, replay, stats, viewerCount,
        reservationCount, deleted, version, eventId, createdAt, occurredAt, enrichmentStatus,
        enrichmentAttempts);
  }

  public LiveReadModel ended(LiveEndReason reason, Instant endedAt, String eventId,
      Instant occurredAt) {
    return new LiveReadModel(liveUuid, LiveStatus.TERMINATED, reason, cancelReason, title,
        description, thumbnail, category, hashtags, scheduledStartAt, scheduledEndAt,
        autoCancelAt, startedAt, endedAt, canceledAt, shop, hosts, products, coupons, hasCoupon,
        chatEnabled, chatChannel, playbackUrl, notice, replay, stats, viewerCount,
        reservationCount, deleted, version, eventId, createdAt, occurredAt, enrichmentStatus,
        enrichmentAttempts);
  }

  public LiveReadModel ready(Instant occurredAt) {
    return new LiveReadModel(liveUuid, LiveStatus.READY, endReason, cancelReason, title,
        description, thumbnail, category, hashtags, scheduledStartAt, scheduledEndAt,
        autoCancelAt, startedAt, endedAt, canceledAt, shop, hosts, products, coupons, hasCoupon,
        chatEnabled, chatChannel, playbackUrl, notice, replay, stats, viewerCount,
        reservationCount, deleted, version, lastEventId, createdAt, occurredAt, enrichmentStatus,
        enrichmentAttempts);
  }

  public LiveReadModel canceled(LiveCancelReason reason, Instant canceledAt, String eventId,
      Instant occurredAt) {
    return new LiveReadModel(liveUuid, LiveStatus.CANCELED, endReason, reason, title,
        description, thumbnail, category, hashtags, scheduledStartAt, scheduledEndAt,
        autoCancelAt, startedAt, endedAt, canceledAt, shop, hosts, products, coupons, hasCoupon,
        chatEnabled, chatChannel, playbackUrl, notice, replay, stats, viewerCount,
        reservationCount, deleted, version, eventId, createdAt, occurredAt, enrichmentStatus,
        enrichmentAttempts);
  }

  // 쇼핑몰·쿠폰 상세를 채운 결과를 반영한다. 쿠폰이 하나도 남지 않으면 쿠폰 없음으로 본다.
  public LiveReadModel withHosts(List<Host> enrichedHosts) {
    return new LiveReadModel(liveUuid, status, endReason, cancelReason, title, description,
        thumbnail, category, hashtags, scheduledStartAt, scheduledEndAt, autoCancelAt, startedAt,
        endedAt, canceledAt, shop, enrichedHosts, products, coupons, hasCoupon, chatEnabled,
        chatChannel, playbackUrl, notice, replay, stats, viewerCount, reservationCount, deleted,
        version, lastEventId, createdAt, updatedAt, enrichmentStatus, enrichmentAttempts);
  }

  public LiveReadModel withEnrichment(Shop enrichedShop, List<Product> enrichedProducts,
      List<Coupon> enrichedCoupons, EnrichmentStatus enrichment, int attempts) {
    return new LiveReadModel(liveUuid, status, endReason, cancelReason, title, description,
        thumbnail, category, hashtags, scheduledStartAt, scheduledEndAt, autoCancelAt, startedAt,
        endedAt, canceledAt, enrichedShop, hosts, enrichedProducts, enrichedCoupons,
        !enrichedCoupons.isEmpty(), chatEnabled, chatChannel, playbackUrl, notice, replay, stats,
        viewerCount, reservationCount, deleted, version, lastEventId, createdAt, updatedAt,
        enrichment, attempts);
  }

  public LiveReadModel withViewerCount(long count) {
    return new LiveReadModel(liveUuid, status, endReason, cancelReason, title, description,
        thumbnail, category, hashtags, scheduledStartAt, scheduledEndAt, autoCancelAt, startedAt,
        endedAt, canceledAt, shop, hosts, products, coupons, hasCoupon, chatEnabled, chatChannel,
        playbackUrl, notice, replay, stats, count, reservationCount, deleted, version,
        lastEventId, createdAt, updatedAt, enrichmentStatus, enrichmentAttempts);
  }

  // 쿠폰 공개 상태는 쿠폰 서비스가 가진 값이라 읽기 모델 스냅샷에 저장하지 않고, 조회할 때 채워서 돌려준다.
  public LiveReadModel withCouponUnlocks(Map<UUID, Instant> unlockedAtByCoupon) {
    if (coupons == null) {
      return this;
    }
    List<Coupon> unlockedCoupons = coupons.stream()
        .map(coupon -> coupon.withUnlockedAt(unlockedAtByCoupon.get(coupon.couponUuid())))
        .toList();
    return new LiveReadModel(liveUuid, status, endReason, cancelReason, title, description,
        thumbnail, category, hashtags, scheduledStartAt, scheduledEndAt, autoCancelAt, startedAt,
        endedAt, canceledAt, shop, hosts, products, unlockedCoupons, hasCoupon, chatEnabled,
        chatChannel, playbackUrl, notice, replay, stats, viewerCount, reservationCount, deleted,
        version, lastEventId, createdAt, updatedAt, enrichmentStatus, enrichmentAttempts);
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

    public Coupon withUnlockedAt(Instant at) {
      return new Coupon(couponUuid, name, discountType, discountValue, maxDiscountAmount,
          minOrderAmount, validUntil, unlockViewerCount, at != null, at);
    }
  }

  public record Notice(String content, Instant updatedAt) {}

  public record Replay(ReplayStatus status, String videoUrl, Integer durationSec) {}

  public record Stats(Integer peakViewers, Integer uniqueViewers) {}
}
