package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.application.dto.LiveSummary;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Coupon;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Host;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Notice;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Product;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Replay;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Shop;
import com.teamon5.livepick.livecoupon.domain.enums.DiscountType;
import com.teamon5.livepick.liveproduct.domain.enums.StockStatus;
import com.teamon5.livepick.livereplay.domain.enums.ReplayStatus;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

public sealed interface LiveDetailResponse
    permits LiveDetailResponse.Canceled, LiveDetailResponse.Detail {

  static LiveDetailResponse from(LiveSummary summary) {
    LiveReadModel live = summary.live();
    if (live.status() == LiveStatus.CANCELED) {
      return new Canceled(live.liveUuid(), live.status());
    }
    return Detail.from(summary);
  }

  record Canceled(UUID liveId, LiveStatus status) implements LiveDetailResponse {}

  record Detail(
      UUID liveId,
      LiveStatus status,
      String title,
      String description,
      String thumbnailUrl,
      LiveCategory category,
      List<String> hashtags,
      Instant scheduledStartAt,
      Instant scheduledEndAt,
      Instant startedAt,
      Instant endedAt,
      LiveEndReason endReason,
      Long viewerCount,
      ShopResponse shop,
      List<HostResponse> hosts,
      List<ProductResponse> products,
      List<CouponResponse> coupons,
      NoticeResponse notice,
      String playbackUrl,
      ReplayResponse replay,
      boolean isReserved) implements LiveDetailResponse {

    static Detail from(LiveSummary summary) {
      LiveReadModel live = summary.live();
      return new Detail(
          live.liveUuid(),
          live.status(),
          live.title(),
          live.description(),
          live.thumbnail() == null ? null : live.thumbnail().url(),
          live.category(),
          live.hashtags() == null ? List.of() : live.hashtags(),
          live.scheduledStartAt(),
          live.scheduledEndAt(),
          live.startedAt(),
          live.endedAt(),
          live.endReason(),
          summary.viewerCount(),
          ShopResponse.from(live.shop()),
          sortedMap(live.hosts(), Comparator.comparingInt(Host::displayOrder),
              HostResponse::from),
          sortedMap(live.products(), Comparator.comparingInt(Product::displayOrder),
              ProductResponse::from),
          live.coupons() == null ? List.of() : live.coupons().stream()
              .map(CouponResponse::from)
              .toList(),
          NoticeResponse.from(live.notice()),
          live.onAir() ? live.playbackUrl() : null,
          ReplayResponse.from(live.replay()),
          summary.reserved());
    }

    private static <T, R> List<R> sortedMap(List<T> items, Comparator<T> order,
        Function<T, R> mapper) {
      if (items == null) {
        return List.of();
      }
      return items.stream()
          .sorted(order)
          .map(mapper)
          .toList();
    }
  }

  record ShopResponse(UUID shopId, String name, String logoUrl) {

    static ShopResponse from(Shop shop) {
      return shop == null ? null : new ShopResponse(shop.shopUuid(), shop.name(), shop.logoUrl());
    }
  }

  record HostResponse(String nickname, String profileImageUrl) {

    static HostResponse from(Host host) {
      return new HostResponse(host.nickname(),
          host.profileImage() == null ? null : host.profileImage().url());
    }
  }

  record ProductResponse(
      UUID productId,
      UUID productOptionId,
      String productName,
      String optionName,
      String imageUrl,
      long price,
      int discountRate,
      long salePrice,
      StockStatus stockStatus,
      int displayOrder) {

    static ProductResponse from(Product product) {
      return new ProductResponse(product.productUuid(), product.productOptionUuid(),
          product.productName(), product.optionName(), product.imageUrl(), product.price(),
          product.discountRate(), product.salePrice(), product.stockStatus(),
          product.displayOrder());
    }
  }

  record CouponResponse(
      UUID couponId,
      String name,
      DiscountType discountType,
      long discountValue,
      Long maxDiscountAmount,
      long minOrderAmount,
      Instant validUntil,
      int unlockViewerCount,
      boolean unlocked,
      Instant unlockedAt) {

    static CouponResponse from(Coupon coupon) {
      return new CouponResponse(coupon.couponUuid(), coupon.name(), coupon.discountType(),
          coupon.discountValue(), coupon.maxDiscountAmount(), coupon.minOrderAmount(),
          coupon.validUntil(), coupon.unlockViewerCount(), coupon.unlocked(),
          coupon.unlockedAt());
    }
  }

  record NoticeResponse(String content, Instant updatedAt) {

    static NoticeResponse from(Notice notice) {
      return notice == null ? null : new NoticeResponse(notice.content(), notice.updatedAt());
    }
  }

  record ReplayResponse(ReplayStatus status, String videoUrl, Integer durationSec) {

    static ReplayResponse from(Replay replay) {
      return replay == null
          ? null
          : new ReplayResponse(replay.status(), replay.videoUrl(), replay.durationSec());
    }
  }
}
