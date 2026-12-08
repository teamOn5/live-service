package com.teamon5.livepick.liveproduct.application.facade;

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
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.liveproduct.application.client.LiveProductLock;
import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import com.teamon5.livepick.liveproduct.application.service.LiveProductService;
import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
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
class LiveProductFacadeTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();
  private static final UUID LIVE_UUID = UUID.randomUUID();
  private static final UUID OPTION_ID = UUID.randomUUID();
  private static final List<LiveProductCommand> COMMANDS =
      List.of(new LiveProductCommand(UUID.randomUUID(), OPTION_ID));

  private final ShopPermissionService shopPermissionService = mock(ShopPermissionService.class);
  private final LiveProductLock liveProductLock = mock(LiveProductLock.class);
  private final TransactionTemplate transactionTemplate = mock(TransactionTemplate.class);
  private final LiveQueryService liveQueryService = mock(LiveQueryService.class);
  private final LiveProductService liveProductService = mock(LiveProductService.class);
  private final LiveProductFacade facade = new LiveProductFacade(shopPermissionService,
      liveProductLock, transactionTemplate, liveQueryService, liveProductService);

  @BeforeEach
  void setUp() {
    when(liveProductLock.execute(eq(LIVE_UUID), any(Supplier.class)))
        .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
    when(transactionTemplate.execute(any(TransactionCallback.class)))
        .thenAnswer(invocation -> invocation.<TransactionCallback<?>>getArgument(0)
            .doInTransaction(null));
  }

  @Test
  void 권한_확인_뒤_락과_트랜잭션_안에서_라이브를_확인하고_상품을_추가한다() {
    List<LiveProduct> added = List.of(new LiveProduct(LIVE_UUID, UUID.randomUUID(), OPTION_ID, 0,
        LocalDateTime.of(2026, 12, 1, 9, 0)));
    when(liveProductService.add(LIVE_UUID, COMMANDS)).thenReturn(added);

    assertThat(facade.add(SHOP_ID, USER_ID, LIVE_UUID, COMMANDS)).isEqualTo(added);

    InOrder order = inOrder(shopPermissionService, liveProductLock, transactionTemplate,
        liveQueryService, liveProductService);
    order.verify(shopPermissionService).validateWritable(SHOP_ID, USER_ID);
    order.verify(liveProductLock).execute(eq(LIVE_UUID), any(Supplier.class));
    order.verify(transactionTemplate).execute(any(TransactionCallback.class));
    order.verify(liveQueryService).requireEditable(LIVE_UUID, SHOP_ID);
    order.verify(liveProductService).add(LIVE_UUID, COMMANDS);
  }

  @Test
  void 권한_확인_뒤_락과_트랜잭션_안에서_라이브를_확인하고_상품을_삭제한다() {
    facade.remove(SHOP_ID, USER_ID, LIVE_UUID, OPTION_ID);

    InOrder order = inOrder(shopPermissionService, liveProductLock, transactionTemplate,
        liveQueryService, liveProductService);
    order.verify(shopPermissionService).validateWritable(SHOP_ID, USER_ID);
    order.verify(liveProductLock).execute(eq(LIVE_UUID), any(Supplier.class));
    order.verify(transactionTemplate).execute(any(TransactionCallback.class));
    order.verify(liveQueryService).requireEditable(LIVE_UUID, SHOP_ID);
    order.verify(liveProductService).remove(LIVE_UUID, OPTION_ID);
  }

  @Test
  void 쇼핑몰_관리자가_아니면_락을_잡지_않고_403() {
    doThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
        .when(shopPermissionService).validateWritable(SHOP_ID, USER_ID);

    assertThatThrownBy(() -> facade.add(SHOP_ID, USER_ID, LIVE_UUID, COMMANDS))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
    assertThatThrownBy(() -> facade.remove(SHOP_ID, USER_ID, LIVE_UUID, OPTION_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
    verifyNoInteractions(liveProductLock, liveQueryService, liveProductService);
  }

  @Test
  void 편집할_수_없는_라이브면_상품을_바꾸지_않는다() {
    doThrow(new BusinessException(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION))
        .when(liveQueryService).requireEditable(LIVE_UUID, SHOP_ID);

    assertThatThrownBy(() -> facade.add(SHOP_ID, USER_ID, LIVE_UUID, COMMANDS))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    assertThatThrownBy(() -> facade.remove(SHOP_ID, USER_ID, LIVE_UUID, OPTION_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    verifyNoInteractions(liveProductService);
  }
}
