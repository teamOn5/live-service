package com.teamon5.livepick.livecoupon.application.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.livecoupon.application.client.LiveCouponLock;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponService;
import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

@SuppressWarnings("unchecked")
class LiveCouponFacadeTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();
  private static final UUID LIVE_UUID = UUID.randomUUID();
  private static final List<UUID> COUPONS = List.of(UUID.randomUUID());

  private final ShopPermissionService shopPermissionService = mock(ShopPermissionService.class);
  private final LiveCouponLock liveCouponLock = mock(LiveCouponLock.class);
  private final TransactionTemplate transactionTemplate = mock(TransactionTemplate.class);
  private final LiveQueryService liveQueryService = mock(LiveQueryService.class);
  private final LiveCouponService liveCouponService = mock(LiveCouponService.class);
  private final LiveCouponFacade facade = new LiveCouponFacade(shopPermissionService,
      liveCouponLock, transactionTemplate, liveQueryService, liveCouponService);

  @BeforeEach
  void setUp() {
    when(liveCouponLock.execute(eq(LIVE_UUID), any(Supplier.class)))
        .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
    when(transactionTemplate.execute(any(TransactionCallback.class)))
        .thenAnswer(invocation -> invocation.<TransactionCallback<?>>getArgument(0)
            .doInTransaction(null));
  }

  @Test
  void 권한_확인_뒤_락과_트랜잭션_안에서_라이브를_확인하고_쿠폰을_추가한다() {
    List<LiveCoupon> added = List.of(new LiveCoupon(LIVE_UUID, COUPONS.get(0), 0,
        LocalDateTime.of(2026, 12, 1, 9, 0)));
    when(liveCouponService.add(LIVE_UUID, COUPONS)).thenReturn(added);

    assertThat(facade.add(SHOP_ID, USER_ID, LIVE_UUID, COUPONS)).isEqualTo(added);

    InOrder order = inOrder(shopPermissionService, liveCouponLock, transactionTemplate,
        liveQueryService, liveCouponService);
    order.verify(shopPermissionService).validateWritable(SHOP_ID, USER_ID);
    order.verify(liveCouponLock).execute(eq(LIVE_UUID), any(Supplier.class));
    order.verify(transactionTemplate).execute(any(TransactionCallback.class));
    order.verify(liveQueryService).requireEditable(LIVE_UUID, SHOP_ID);
    order.verify(liveCouponService).add(LIVE_UUID, COUPONS);
  }

  @Test
  void 쇼핑몰_관리자가_아니면_락을_잡지_않고_403() {
    doThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
        .when(shopPermissionService).validateWritable(SHOP_ID, USER_ID);

    assertThatThrownBy(() -> facade.add(SHOP_ID, USER_ID, LIVE_UUID, COUPONS))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
    verifyNoInteractions(liveCouponLock, liveQueryService, liveCouponService);
  }

  @Test
  void 삭제는_권한_확인_뒤_락과_트랜잭션_안에서_라이브를_확인하고_쿠폰을_지운다() {
    facade.remove(SHOP_ID, USER_ID, LIVE_UUID, COUPONS.get(0));

    InOrder order = inOrder(shopPermissionService, liveCouponLock, transactionTemplate,
        liveQueryService, liveCouponService);
    order.verify(shopPermissionService).validateWritable(SHOP_ID, USER_ID);
    order.verify(liveCouponLock).execute(eq(LIVE_UUID), any(Supplier.class));
    order.verify(transactionTemplate).execute(any(TransactionCallback.class));
    order.verify(liveQueryService).requireEditable(LIVE_UUID, SHOP_ID);
    order.verify(liveCouponService).remove(LIVE_UUID, COUPONS.get(0));
  }

  @Test
  void 삭제할_때_쇼핑몰_관리자가_아니면_락을_잡지_않고_403() {
    doThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
        .when(shopPermissionService).validateWritable(SHOP_ID, USER_ID);

    assertThatThrownBy(() -> facade.remove(SHOP_ID, USER_ID, LIVE_UUID, COUPONS.get(0)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
    verifyNoInteractions(liveCouponLock, liveQueryService, liveCouponService);
  }
}
