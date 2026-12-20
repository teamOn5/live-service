package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.client.ProductInfoClient;
import com.teamon5.livepick.live.application.client.ShopCouponClient;
import com.teamon5.livepick.live.application.client.ShopInfoClient;
import com.teamon5.livepick.live.application.dto.ProductInfo;
import com.teamon5.livepick.live.application.dto.ShopCouponInfo;
import com.teamon5.livepick.live.application.dto.ShopInfo;
import com.teamon5.livepick.live.domain.enums.EnrichmentStatus;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.ShopStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Coupon;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Product;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Shop;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.media.application.service.MediaQueryService;
import com.teamon5.livepick.livecoupon.domain.enums.DiscountType;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveReadEnrichmentServiceImplTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID PRODUCT_ID = UUID.randomUUID();
  private static final UUID OPTION_ID = UUID.randomUUID();
  private static final UUID COUPON_ID = UUID.randomUUID();

  private final ShopInfoClient shopInfoClient = mock(ShopInfoClient.class);
  private final ProductInfoClient productInfoClient = mock(ProductInfoClient.class);
  private final ShopCouponClient shopCouponClient = mock(ShopCouponClient.class);
  private final LiveReadRepository liveReadRepository = mock(LiveReadRepository.class);
  private final LiveRepository liveRepository = mock(LiveRepository.class);
  private final MediaQueryService mediaQueryService = mock(MediaQueryService.class);
  private final LiveReadEnrichmentServiceImpl service = new LiveReadEnrichmentServiceImpl(
      shopInfoClient, productInfoClient, shopCouponClient, liveReadRepository, liveRepository,
      mediaQueryService);

  @Test
  void 쇼핑몰_상품_쿠폰을_찾으면_상세를_채우고_COMPLETED로_바꾼다() {
    stubShop();
    when(productInfoClient.findProduct(eq(PRODUCT_ID), any())).thenReturn(Optional.of(productInfo(SHOP_ID,
        "ON_SALE", OPTION_ID)));
    when(shopCouponClient.findShopCoupon(COUPON_ID))
        .thenReturn(Optional.of(liveCoupon(Instant.now().plus(1, ChronoUnit.DAYS))));

    LiveReadModel result = service.enrich(pendingLive(List.of(productPlaceholder()),
        List.of(COUPON_ID), 0));

    assertThat(result.shop().name()).isEqualTo("니트공방");
    assertThat(result.shop().status()).isEqualTo(ShopStatus.ACTIVE);
    assertThat(result.products()).extracting(Product::productName).containsExactly("면 티셔츠");
    assertThat(result.products()).extracting(Product::optionName).containsExactly("블랙 / M");
    assertThat(result.products()).extracting(Product::price).containsExactly(18000L);
    assertThat(result.coupons()).extracting(Coupon::name).containsExactly("라이브 한정 3,000원");
    assertThat(result.hasCoupon()).isTrue();
    assertThat(result.enrichmentStatus()).isEqualTo(EnrichmentStatus.COMPLETED);
    assertThat(result.enrichmentAttempts()).isEqualTo(1);
  }

  @Test
  void 다른_쇼핑몰이거나_품절이거나_옵션이_다른_상품은_읽기_모델에서_뺀다() {
    stubShop();
    UUID otherShop = UUID.randomUUID();
    UUID otherProduct = UUID.randomUUID();
    UUID soldOutProduct = UUID.randomUUID();
    UUID otherOptionProduct = UUID.randomUUID();
    when(productInfoClient.findProduct(eq(otherProduct), any()))
        .thenReturn(Optional.of(productInfo(otherShop, "ON_SALE", OPTION_ID)));
    when(productInfoClient.findProduct(eq(soldOutProduct), any()))
        .thenReturn(Optional.of(productInfo(SHOP_ID, "SOLD_OUT", OPTION_ID)));
    when(productInfoClient.findProduct(eq(otherOptionProduct), any()))
        .thenReturn(Optional.of(productInfo(SHOP_ID, "ON_SALE", UUID.randomUUID())));

    LiveReadModel result = service.enrich(pendingLive(List.of(
        new Product(otherProduct, OPTION_ID, null, null, null, 0L, 0, 0L, 0),
        new Product(soldOutProduct, OPTION_ID, null, null, null, 0L, 0, 0L, 1),
        new Product(otherOptionProduct, OPTION_ID, null, null, null, 0L, 0, 0L, 2)),
        List.of(), 0));

    assertThat(result.products()).isEmpty();
    assertThat(result.enrichmentStatus()).isEqualTo(EnrichmentStatus.COMPLETED);
  }

  @Test
  void 라이브_전용이_아니거나_기간이_지난_쿠폰과_없는_쿠폰은_읽기_모델에서_뺀다() {
    stubShop();
    UUID generalCouponId = UUID.randomUUID();
    UUID expiredCouponId = UUID.randomUUID();
    UUID missingCouponId = UUID.randomUUID();
    ShopCouponInfo generalCoupon = new ShopCouponInfo(generalCouponId, false, "일반",
        DiscountType.AMOUNT, 1000L, null, 0L, 0, Instant.now().plus(1, ChronoUnit.DAYS));
    when(shopCouponClient.findShopCoupon(generalCouponId)).thenReturn(Optional.of(generalCoupon));
    when(shopCouponClient.findShopCoupon(expiredCouponId))
        .thenReturn(Optional.of(liveCoupon(Instant.now().minus(1, ChronoUnit.DAYS))));
    when(shopCouponClient.findShopCoupon(missingCouponId)).thenReturn(Optional.empty());

    LiveReadModel result = service.enrich(pendingLive(List.of(),
        List.of(generalCouponId, expiredCouponId, missingCouponId), 0));

    assertThat(result.coupons()).isEmpty();
    assertThat(result.hasCoupon()).isFalse();
    assertThat(result.enrichmentStatus()).isEqualTo(EnrichmentStatus.COMPLETED);
  }

  @Test
  void 외부_장애가_나면_PENDING으로_두고_시도_횟수를_올린다() {
    when(shopInfoClient.findShop(SHOP_ID))
        .thenThrow(new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_ERROR));
    when(productInfoClient.findProduct(eq(PRODUCT_ID), any()))
        .thenThrow(new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_ERROR));
    when(shopCouponClient.findShopCoupon(COUPON_ID))
        .thenThrow(new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_ERROR));

    LiveReadModel result = service.enrich(pendingLive(List.of(productPlaceholder()),
        List.of(COUPON_ID), 1));

    assertThat(result.enrichmentStatus()).isEqualTo(EnrichmentStatus.PENDING);
    assertThat(result.enrichmentAttempts()).isEqualTo(2);
    assertThat(result.coupons()).extracting(Coupon::couponUuid).containsExactly(COUPON_ID);
    assertThat(result.products()).extracting(Product::productUuid).containsExactly(PRODUCT_ID);
  }

  @Test
  void 상품_조회_중_장애가_나도_PENDING으로_두고_자리표시자를_유지한다() {
    stubShop();
    when(productInfoClient.findProduct(eq(PRODUCT_ID), any()))
        .thenThrow(new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_ERROR));

    LiveReadModel result = service.enrich(pendingLive(List.of(productPlaceholder()),
        List.of(), 0));

    assertThat(result.enrichmentStatus()).isEqualTo(EnrichmentStatus.PENDING);
    assertThat(result.products()).extracting(Product::productUuid).containsExactly(PRODUCT_ID);
  }

  @Test
  void 시도_횟수가_최대에_닿으면_FAILED로_바꿔_더_재시도하지_않는다() {
    when(shopInfoClient.findShop(SHOP_ID))
        .thenThrow(new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_ERROR));

    LiveReadModel result = service.enrich(pendingLive(List.of(), List.of(), 4));

    assertThat(result.enrichmentStatus()).isEqualTo(EnrichmentStatus.FAILED);
    assertThat(result.enrichmentAttempts()).isEqualTo(5);
  }

  @Test
  void 쇼핑몰이_없으면_재시도해도_소용없으므로_바로_FAILED로_둔다() {
    when(shopInfoClient.findShop(SHOP_ID)).thenReturn(Optional.empty());

    LiveReadModel result = service.enrich(pendingLive(List.of(), List.of(), 0));

    assertThat(result.enrichmentStatus()).isEqualTo(EnrichmentStatus.FAILED);
  }

  @Test
  void 대기_중인_읽기_모델을_재시도하면_결과를_다시_저장한다() {
    stubShop();
    LiveReadModel pending = pendingLive(List.of(), List.of(), 0);
    when(liveReadRepository.findPendingEnrichment(50)).thenReturn(List.of(pending));

    service.retryPending(50);

    verify(liveReadRepository).save(any(LiveReadModel.class));
  }

  private void stubShop() {
    when(shopInfoClient.findShop(SHOP_ID))
        .thenReturn(Optional.of(new ShopInfo(SHOP_ID, "니트공방", ShopStatus.ACTIVE)));
  }

  private static Product productPlaceholder() {
    return new Product(PRODUCT_ID, OPTION_ID, null, null, null, 0L, 0, 0L, 0);
  }

  private static ProductInfo productInfo(UUID shopUuid, String saleStatus, UUID optionUuid) {
    return new ProductInfo(PRODUCT_ID, shopUuid, "면 티셔츠", "https://cdn/tee.png", saleStatus,
        18000L, 21000L, optionUuid, "블랙 / M");
  }

  private static ShopCouponInfo liveCoupon(Instant validUntil) {
    return new ShopCouponInfo(COUPON_ID, true, "라이브 한정 3,000원", DiscountType.AMOUNT, 3000L,
        null, 30000L, 0, validUntil);
  }

  private static LiveReadModel pendingLive(List<Product> products, List<UUID> couponIds,
      int attempts) {
    List<Coupon> couponPlaceholders = couponIds.stream()
        .map(id -> new Coupon(id, null, null, 0L, null, 0L, null, 0, false, null))
        .toList();
    return new LiveReadModel(UUID.randomUUID(), LiveStatus.CREATED, null, null, "겨울 니트",
        null, null, LiveCategory.FASHION, List.of(), Instant.now(), Instant.now(),
        null, null, null, null, new Shop(SHOP_ID, null, null, ShopStatus.ACTIVE), List.of(),
        products, couponPlaceholders, !couponPlaceholders.isEmpty(), false, null, "url", null,
        null, null, 0L, 0L, false, 0L, "event-1", Instant.now(), Instant.now(),
        EnrichmentStatus.PENDING, attempts);
  }
}
