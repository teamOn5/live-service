package com.teamon5.livepick.livecoupon.application.facade;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.client.ShopCouponClient;
import com.teamon5.livepick.live.application.dto.ShopCouponInfo;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.liveview.application.dto.ViewerCountResult;
import com.teamon5.livepick.liveview.application.service.LiveViewerSessionService;
import com.teamon5.livepick.livecoupon.application.client.LiveCouponLock;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponService;
import com.teamon5.livepick.livecoupon.domain.enums.DiscountType;
import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

@SuppressWarnings("unchecked")
class LiveCouponUnlockFacadeTest {

  private static final UUID LIVE_UUID = UUID.randomUUID();
  private static final UUID SHOP_COUPON_UUID = UUID.randomUUID();
  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  private final LiveQueryService liveQueryService = mock(LiveQueryService.class);
  private final LiveViewerSessionService liveViewerSessionService =
      mock(LiveViewerSessionService.class);
  private final ShopCouponClient shopCouponClient = mock(ShopCouponClient.class);
  private final LiveCouponService liveCouponService = mock(LiveCouponService.class);
  private final LiveCouponLock liveCouponLock = mock(LiveCouponLock.class);
  private final TransactionTemplate transactionTemplate = mock(TransactionTemplate.class);
  private final LiveCouponUnlockFacade facade = new LiveCouponUnlockFacade(liveQueryService,
      liveViewerSessionService, shopCouponClient, liveCouponService, liveCouponLock,
      transactionTemplate);

  @BeforeEach
  void setUp() {
    when(liveCouponLock.execute(eq(LIVE_UUID), any(Supplier.class)))
        .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
    when(transactionTemplate.execute(any(TransactionCallback.class)))
        .thenAnswer(invocation -> invocation.<TransactionCallback<?>>getArgument(0)
            .doInTransaction(null));
    when(liveCouponService.findAllLocked()).thenReturn(List.of(
        new LiveCoupon(LIVE_UUID, SHOP_COUPON_UUID, 0, NOW)));
    when(liveQueryService.getStatus(LIVE_UUID)).thenReturn(LiveStatus.RUNNING);
  }

  @Test
  void 기준값이_없으면_쇼핑몰_쿠폰에서_가져와_시청자_수와_함께_판정한다() {
    when(shopCouponClient.findShopCoupon(SHOP_COUPON_UUID)).thenReturn(
        Optional.of(shopCoupon(5)));
    when(liveViewerSessionService.countViewers(LIVE_UUID))
        .thenReturn(new ViewerCountResult(5, 9));

    facade.unlockReached(NOW);

    verify(liveCouponService).unlockReached(LIVE_UUID, Map.of(SHOP_COUPON_UUID, 5), 5, NOW);
  }

  @Test
  void 방송이_진행_중이_아니면_외부_호출과_판정을_하지_않는다() {
    when(liveQueryService.getStatus(LIVE_UUID)).thenReturn(LiveStatus.TERMINATED);

    facade.unlockReached(NOW);

    verify(shopCouponClient, never()).findShopCoupon(any());
    verify(liveCouponService, never()).unlockReached(any(), any(), anyLong(), any());
  }

  @Test
  void 쇼핑몰_장애가_나면_해당_라이브만_건너뛰고_판정하지_않는다() {
    when(shopCouponClient.findShopCoupon(SHOP_COUPON_UUID))
        .thenThrow(new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_ERROR));

    facade.unlockReached(NOW);

    verify(liveCouponService, never()).unlockReached(any(), any(), anyLong(), any());
  }

  private ShopCouponInfo shopCoupon(int unlockViewerCount) {
    return new ShopCouponInfo(SHOP_COUPON_UUID, true, "쿠폰", DiscountType.AMOUNT, 1000L, null,
        0L, unlockViewerCount, null);
  }
}
