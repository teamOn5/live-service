package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Product;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public record SellerLiveItemResponse(
    UUID liveId,
    String title,
    LiveCategory category,
    LiveStatus status,
    Instant createdAt,
    Instant scheduledStartAt,
    Instant scheduledEndAt,
    Instant startedAt,
    Instant endedAt,
    Instant canceledAt,
    Instant autoCancelAt,
    int hostCount,
    int productCount,
    String productPreviewName,
    int couponCount) {

  public static SellerLiveItemResponse from(LiveReadModel live) {
    List<Product> products = live.products() == null ? List.of() : live.products();
    return new SellerLiveItemResponse(
        live.liveUuid(),
        live.title(),
        live.category(),
        live.status(),
        live.createdAt(),
        live.scheduledStartAt(),
        live.scheduledEndAt(),
        live.startedAt(),
        live.endedAt(),
        live.canceledAt(),
        live.autoCancelAt(),
        live.hosts() == null ? 0 : live.hosts().size(),
        products.size(),
        previewProductName(products),
        live.coupons() == null ? 0 : live.coupons().size());
  }

  private static String previewProductName(List<Product> products) {
    return products.stream()
        .min(Comparator.comparingInt(Product::displayOrder))
        .map(Product::productName)
        .orElse(null);
  }
}
