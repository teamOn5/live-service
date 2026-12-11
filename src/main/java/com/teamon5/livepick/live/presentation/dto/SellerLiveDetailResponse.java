package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.application.dto.SellerLiveDetailResult;
import com.teamon5.livepick.live.domain.enums.LiveCancelReason;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Host;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Product;
import com.teamon5.livepick.live.presentation.dto.LiveDetailResponse.CouponResponse;
import com.teamon5.livepick.live.presentation.dto.LiveDetailResponse.HostResponse;
import com.teamon5.livepick.live.presentation.dto.LiveDetailResponse.NoticeResponse;
import com.teamon5.livepick.live.presentation.dto.LiveDetailResponse.ProductResponse;
import com.teamon5.livepick.live.presentation.dto.LiveDetailResponse.ReplayResponse;
import com.teamon5.livepick.live.presentation.dto.LiveDetailResponse.ShopResponse;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public record SellerLiveDetailResponse(
    UUID liveId,
    LiveStatus status,
    String title,
    String description,
    String thumbnailUrl,
    LiveCategory category,
    List<String> hashtags,
    Instant scheduledStartAt,
    Instant scheduledEndAt,
    Instant autoCancelAt,
    Instant startedAt,
    Instant endedAt,
    Instant canceledAt,
    LiveEndReason endReason,
    LiveCancelReason cancelReason,
    Long viewerCount,
    long reservationCount,
    ShopResponse shop,
    List<HostResponse> hosts,
    List<ProductResponse> products,
    List<CouponResponse> coupons,
    NoticeResponse notice,
    String playbackUrl,
    String previewPlaybackUrl,
    ReplayResponse replay) {

  public static SellerLiveDetailResponse from(SellerLiveDetailResult result) {
    LiveReadModel live = result.live();
    return new SellerLiveDetailResponse(
        live.liveUuid(),
        live.status(),
        live.title(),
        live.description(),
        live.thumbnail() == null ? null : live.thumbnail().url(),
        live.category(),
        live.hashtags() == null ? List.of() : live.hashtags(),
        live.scheduledStartAt(),
        live.scheduledEndAt(),
        live.autoCancelAt(),
        live.startedAt(),
        live.endedAt(),
        live.canceledAt(),
        live.endReason(),
        live.cancelReason(),
        live.onAir() ? live.viewerCount() : null,
        live.reservationCount(),
        ShopResponse.from(live.shop()),
        sortedHosts(live),
        sortedProducts(live),
        live.coupons() == null ? List.of() : live.coupons().stream()
            .map(CouponResponse::from)
            .toList(),
        NoticeResponse.from(live.notice()),
        live.onAir() ? live.playbackUrl() : null,
        result.previewPlaybackUrl(),
        ReplayResponse.from(live.replay()));
  }

  private static List<HostResponse> sortedHosts(LiveReadModel live) {
    if (live.hosts() == null) {
      return List.of();
    }
    return live.hosts().stream()
        .sorted(Comparator.comparingInt(Host::displayOrder))
        .map(HostResponse::from)
        .toList();
  }

  private static List<ProductResponse> sortedProducts(LiveReadModel live) {
    if (live.products() == null) {
      return List.of();
    }
    return live.products().stream()
        .sorted(Comparator.comparingInt(Product::displayOrder))
        .map(ProductResponse::from)
        .toList();
  }
}
