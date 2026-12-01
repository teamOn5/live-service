package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.application.dto.LiveSummary;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Product;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record LiveItemResponse(
    UUID liveId,
    String title,
    String thumbnailUrl,
    LiveCategory category,
    LiveStatus status,
    Instant scheduledStartAt,
    Instant startedAt,
    Long viewerCount,
    ShopResponse shop,
    List<String> hashtags,
    int productCount,
    List<String> productThumbnails,
    CouponBenefitResponse couponBenefit,
    boolean isReserved) {

  private static final int MAX_PRODUCT_THUMBNAILS = 2;

  public static LiveItemResponse from(LiveSummary summary) {
    LiveReadModel live = summary.live();
    List<Product> products = representativeProducts(live.products());
    return new LiveItemResponse(
        live.liveUuid(),
        live.title(),
        live.thumbnail() == null ? null : live.thumbnail().url(),
        live.category(),
        live.status(),
        live.scheduledStartAt(),
        live.startedAt(),
        summary.viewerCount(),
        ShopResponse.from(live.shop()),
        live.hashtags() == null ? List.of() : live.hashtags(),
        products.size(),
        products.stream()
            .map(Product::imageUrl)
            .filter(Objects::nonNull)
            .limit(MAX_PRODUCT_THUMBNAILS)
            .toList(),
        CouponBenefitResponse.from(live.maxCouponDiscountAmount()),
        summary.reserved());
  }

  // 읽기 모델의 상품은 옵션 단위라서 상품별로 노출 순서가 가장 앞선 옵션 하나만 남긴다.
  private static List<Product> representativeProducts(List<Product> products) {
    if (products == null) {
      return List.of();
    }
    Map<UUID, Product> byProduct = new LinkedHashMap<>();
    products.stream()
        .sorted(Comparator.comparingInt(Product::displayOrder))
        .forEach(product -> byProduct.putIfAbsent(product.productUuid(), product));
    return List.copyOf(byProduct.values());
  }

  public record ShopResponse(UUID shopId, String name, String logoUrl) {

    static ShopResponse from(LiveReadModel.Shop shop) {
      return shop == null ? null : new ShopResponse(shop.shopUuid(), shop.name(), shop.logoUrl());
    }
  }

  public record CouponBenefitResponse(long maxDiscountAmount) {

    static CouponBenefitResponse from(Long maxDiscountAmount) {
      return maxDiscountAmount == null ? null : new CouponBenefitResponse(maxDiscountAmount);
    }
  }
}
