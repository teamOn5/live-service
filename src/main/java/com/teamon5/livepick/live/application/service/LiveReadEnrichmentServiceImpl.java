package com.teamon5.livepick.live.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.client.ProductInfoClient;
import com.teamon5.livepick.live.application.client.ShopCouponClient;
import com.teamon5.livepick.live.application.client.ShopInfoClient;
import com.teamon5.livepick.live.application.dto.ProductInfo;
import com.teamon5.livepick.live.application.dto.ShopCouponInfo;
import com.teamon5.livepick.live.application.dto.ShopInfo;
import com.teamon5.livepick.live.domain.enums.EnrichmentStatus;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.model.LiveHost;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Coupon;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Host;
import com.teamon5.livepick.live.domain.model.LiveReadModel.MediaImage;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Product;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Shop;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.media.application.dto.MediaResult;
import com.teamon5.livepick.media.application.service.MediaQueryService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class LiveReadEnrichmentServiceImpl implements LiveReadEnrichmentService {

  // 일시 장애로 실패한 횟수가 이 값에 닿으면 더 재시도하지 않고 FAILED로 둔다.
  private static final int MAX_ATTEMPTS = 5;
  private static final String ON_SALE = "ON_SALE";
  private static final String LIVE_MEDIA_PATH = "/api/v1/lives/media/";

  private final ShopInfoClient shopInfoClient;
  private final ProductInfoClient productInfoClient;
  private final ShopCouponClient shopCouponClient;
  private final LiveReadRepository liveReadRepository;
  private final LiveRepository liveRepository;
  private final MediaQueryService mediaQueryService;

  public LiveReadEnrichmentServiceImpl(ShopInfoClient shopInfoClient,
      ProductInfoClient productInfoClient, ShopCouponClient shopCouponClient,
      LiveReadRepository liveReadRepository, LiveRepository liveRepository,
      MediaQueryService mediaQueryService) {
    this.shopInfoClient = shopInfoClient;
    this.productInfoClient = productInfoClient;
    this.shopCouponClient = shopCouponClient;
    this.liveReadRepository = liveReadRepository;
    this.liveRepository = liveRepository;
    this.mediaQueryService = mediaQueryService;
  }

  // 쇼핑몰이 없으면 재시도해도 소용없으므로 바로 FAILED로 둔다.
  // 상품은 같은 쇼핑몰 소속이고, 판매 중이고, 이벤트의 옵션과 같은 것만 남긴다.
  // 쿠폰은 라이브 전용이고 기간이 지나지 않은 것만 남긴다. 없는 상품·쿠폰은 뺀다.
  // 상품·쿠폰 ID는 PENDING 동안에도 읽기 모델에 남아 있으므로, 재시도할 때 같은 목록으로 다시 조회한다.
  // 쇼핑몰, 상품, 쿠폰, 호스트를 각각 따로 채운다. 한 단계가 실패해도 나머지는 채우고,
  // 실패한 단계는 이전 값(자리표시자)을 남겨 두었다가 다시 시도한다.
  @Override
  public LiveReadModel enrich(LiveReadModel live) {
    int attempts = live.enrichmentAttempts() + 1;
    boolean failed = false;

    LiveReadModel result = live.withHosts(resolveHosts(live.liveUuid()));

    Shop shop = live.shop();
    try {
      Optional<ShopInfo> found = shopInfoClient.findShop(live.shop().shopUuid());
      if (found.isEmpty()) {
        return result.withEnrichment(live.shop(), live.products(), live.coupons(),
            EnrichmentStatus.FAILED, attempts);
      }
      shop = toShop(found.get());
    } catch (BusinessException e) {
      failed = true;
    }

    List<Product> products = live.products();
    try {
      products = resolveProducts(live.products(), live.shop().shopUuid());
    } catch (BusinessException e) {
      failed = true;
    }

    List<Coupon> coupons = live.coupons();
    try {
      coupons = resolveCoupons(live.coupons(), Instant.now());
    } catch (BusinessException e) {
      failed = true;
    }

    EnrichmentStatus status;
    if (!failed) {
      status = EnrichmentStatus.COMPLETED;
    } else {
      status = attempts >= MAX_ATTEMPTS ? EnrichmentStatus.FAILED : EnrichmentStatus.PENDING;
    }
    return result.withEnrichment(shop, products, coupons, status, attempts);
  }

  @Override
  public void retryPending(int limit) {
    liveReadRepository.findPendingEnrichment(limit)
        .forEach(live -> liveReadRepository.save(enrich(live)));
  }

  // 호스트 이름과 사진은 방송 DB에 있으므로 여기서 읽는다. 사진은 미디어 UUID로 바꿔 라이브 미디어 경로를 쓴다.
  private List<Host> resolveHosts(UUID liveUuid) {
    List<LiveHost> hosts = liveRepository.findByLiveUuid(liveUuid)
        .map(Live::getHosts).orElse(List.of());
    Map<Long, MediaResult> media = mediaQueryService.findAllById(hosts.stream()
        .map(LiveHost::getImageMediaId).filter(Objects::nonNull).toList());
    return hosts.stream()
        .map(host -> new Host(host.getName(), profileImage(media.get(host.getImageMediaId())),
            host.getDisplayOrder()))
        .toList();
  }

  private static MediaImage profileImage(MediaResult media) {
    if (media == null) {
      return null;
    }
    return new MediaImage(media.mediaId(), LIVE_MEDIA_PATH + media.mediaId());
  }

  private List<Product> resolveProducts(List<Product> placeholders, UUID shopUuid) {
    List<Product> products = new ArrayList<>();
    for (Product placeholder : placeholders) {
      productInfoClient.findProduct(placeholder.productUuid(), placeholder.productOptionUuid())
          .filter(info -> isSellable(info, shopUuid, placeholder))
          .map(info -> toProduct(info, placeholder.displayOrder()))
          .ifPresent(products::add);
    }
    return products;
  }

  private List<Coupon> resolveCoupons(List<Coupon> placeholders, Instant now) {
    List<Coupon> coupons = new ArrayList<>();
    for (Coupon placeholder : placeholders) {
      shopCouponClient.findShopCoupon(placeholder.couponUuid())
          .filter(info -> isUsable(info, now))
          .map(LiveReadEnrichmentServiceImpl::toCoupon)
          .ifPresent(coupons::add);
    }
    return coupons;
  }

  private static boolean isSellable(ProductInfo info, UUID shopUuid, Product placeholder) {
    return Objects.equals(shopUuid, info.shopUuid())
        && ON_SALE.equals(info.saleStatus())
        && Objects.equals(placeholder.productOptionUuid(), info.productOptionUuid());
  }

  private static boolean isUsable(ShopCouponInfo info, Instant now) {
    boolean notExpired = info.validUntil() == null || info.validUntil().isAfter(now);
    return info.liveCoupon() && notExpired;
  }

  private static Shop toShop(ShopInfo info) {
    return new Shop(info.shopUuid(), info.shopName(), null, info.shopStatus());
  }

  // 상품 API에는 정가와 할인율이 없고 최저·최고가만 있다. 가격은 최저가로, 할인율은 0으로 둔다.
  private static Product toProduct(ProductInfo info, int displayOrder) {
    return new Product(info.productUuid(), info.productOptionUuid(), info.productName(),
        info.optionName(), info.imageUrl(), info.minPrice(), 0, info.minPrice(), displayOrder);
  }

  private static Coupon toCoupon(ShopCouponInfo info) {
    return new Coupon(info.shopCouponUuid(), info.couponName(), info.discountType(),
        info.discountValue(), info.maxDiscountAmount(), info.minOrderAmount(), info.validUntil(),
        info.unlockViewerCount(), false, null);
  }
}
