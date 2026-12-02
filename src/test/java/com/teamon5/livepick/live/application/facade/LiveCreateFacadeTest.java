package com.teamon5.livepick.live.application.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.client.LiveCreateLock;
import com.teamon5.livepick.live.application.dto.LiveCreateCommand;
import com.teamon5.livepick.live.application.dto.LiveCreateCommand.Host;
import com.teamon5.livepick.live.application.dto.LiveCreateResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponService;
import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import com.teamon5.livepick.liveproduct.application.service.LiveProductService;
import com.teamon5.livepick.liveproduct.domain.exception.LiveProductErrorCode;
import com.teamon5.livepick.livestream.application.dto.LiveStreamResult;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import com.teamon5.livepick.media.application.service.MediaCommandService;
import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class LiveCreateFacadeTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final ImageUpload THUMBNAIL = image("thumb.png");
  private static final ImageUpload HOST_IMAGE = image("host.png");
  private static final LocalDateTime NOW = LocalDateTime.of(2099, 12, 1, 9, 0);

  private final ShopPermissionService shopPermissionService = mock(ShopPermissionService.class);
  private final RecordingLock lock = new RecordingLock();
  private final MediaCommandService mediaCommandService = mock(MediaCommandService.class);
  private final LiveCommandService liveCommandService = mock(LiveCommandService.class);
  private final LiveProductService liveProductService = mock(LiveProductService.class);
  private final LiveCouponService liveCouponService = mock(LiveCouponService.class);
  private final LiveStreamService liveStreamService = mock(LiveStreamService.class);
  private final LiveCreateFacade facade = facade(lock);

  @Test
  void 쇼핑몰_관리자가_아니면_락을_잡지_않고_아무것도_만들지_않고_403() {
    LiveCreateCommand command = command();
    doThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
        .when(shopPermissionService).validateWritable(command.shopId(), command.userId());

    assertThatThrownBy(() -> facade.create(command))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
    assertThat(lock.lockedShopIds).isEmpty();
    verifyNoInteractions(mediaCommandService, liveCommandService, liveProductService,
        liveCouponService, liveStreamService);
  }

  @Test
  void 방송을_만들고_상품과_쿠폰과_송출_정보를_같은_방송_ID로_등록한다() {
    LiveCreateCommand command = command();
    Live live = live();
    when(mediaCommandService.createImages(List.of(THUMBNAIL))).thenReturn(List.of(1L));
    when(mediaCommandService.createImages(List.of(HOST_IMAGE))).thenReturn(List.of(2L));
    when(liveCommandService.create(command, 1L, List.of(2L))).thenReturn(live);
    when(liveStreamService.create(live.getLiveUuid()))
        .thenReturn(new LiveStreamResult("sk_abc", "rtmps://ingest/live"));

    LiveCreateResult result = facade.create(command);

    assertThat(result.liveId()).isEqualTo(live.getLiveUuid());
    assertThat(result.status()).isEqualTo(LiveStatus.CREATED);
    assertThat(result.autoCancelAt()).isEqualTo(live.getScheduledStartAt().plusMinutes(10));
    assertThat(result.streamKey()).isEqualTo("sk_abc");
    verify(liveProductService).register(live.getLiveUuid(), command.products(), NOW);
    verify(liveCouponService).register(live.getLiveUuid(), command.couponIds(), NOW);
  }

  @Test
  void 생성_검사를_통과한_뒤에_이미지를_올린다() {
    LiveCreateCommand command = command();
    when(mediaCommandService.createImages(any())).thenReturn(List.of(1L));
    when(liveCommandService.create(any(), any(), any())).thenReturn(live());
    when(liveStreamService.create(any()))
        .thenReturn(new LiveStreamResult("sk_abc", "rtmps://ingest/live"));

    facade.create(command);

    InOrder inOrder = inOrder(liveCommandService, mediaCommandService);
    inOrder.verify(liveCommandService).validateCreatable(command);
    inOrder.verify(mediaCommandService).createImages(List.of(THUMBNAIL));
    inOrder.verify(liveCommandService).create(any(), any(), any());
  }

  @Test
  void 생성_검사에_실패하면_이미지를_올리지_않는다() {
    LiveCreateCommand command = command();
    BusinessException failure = new BusinessException(LiveErrorCode.LIVE_SCHEDULE_OVERLAPPED);
    doThrow(failure).when(liveCommandService).validateCreatable(command);

    assertThatThrownBy(() -> facade.create(command)).isSameAs(failure);
    verifyNoInteractions(mediaCommandService, liveProductService, liveCouponService,
        liveStreamService);
  }

  @Test
  void 쇼핑몰_락_안에서_생성한다() {
    when(mediaCommandService.createImages(any())).thenReturn(List.of(1L));
    when(liveCommandService.create(any(), any(), any())).thenAnswer(invocation -> {
      assertThat(lock.locking).isTrue();
      return live();
    });
    when(liveStreamService.create(any()))
        .thenReturn(new LiveStreamResult("sk_abc", "rtmps://ingest/live"));

    facade.create(command());

    assertThat(lock.lockedShopIds).containsExactly(SHOP_ID);
    assertThat(lock.locking).isFalse();
  }

  @Test
  void 같은_쇼핑몰의_생성이_처리_중이면_아무것도_저장하지_않는다() {
    BusinessException failure = new BusinessException(LiveErrorCode.LIVE_CREATE_IN_PROGRESS);
    assertThatThrownBy(() -> facade(new BusyLock(failure)).create(command())).isSameAs(failure);
    verifyNoInteractions(mediaCommandService, liveCommandService, liveProductService,
        liveCouponService, liveStreamService);
  }

  @Test
  void 중간에_실패하면_예외를_그대로_던지고_다음_단계를_진행하지_않는다() {
    when(mediaCommandService.createImages(any())).thenReturn(List.of(1L));
    when(liveCommandService.create(any(), any(), any())).thenReturn(live());
    BusinessException failure =
        new BusinessException(LiveProductErrorCode.DUPLICATE_LIVE_PRODUCT_OPTION);
    doThrow(failure).when(liveProductService).register(any(), any(), any());

    assertThatThrownBy(() -> facade.create(command())).isSameAs(failure);
    verifyNoInteractions(liveCouponService, liveStreamService);
    assertThat(lock.locking).isFalse();
  }

  private LiveCreateFacade facade(LiveCreateLock liveCreateLock) {
    return new LiveCreateFacade(shopPermissionService, liveCreateLock,
        new TransactionTemplate(mock(PlatformTransactionManager.class)), mediaCommandService,
        liveCommandService, liveProductService, liveCouponService, liveStreamService);
  }

  private LiveCreateCommand command() {
    return new LiveCreateCommand(SHOP_ID, UUID.randomUUID(), "겨울 니트", null,
        LiveCategory.FASHION, THUMBNAIL, List.of(new Host("유진", 0), new Host("민수", null)),
        List.of(HOST_IMAGE), List.of(),
        NOW.plusHours(1), NOW.plusHours(2),
        List.of(new LiveProductCommand(UUID.randomUUID(), UUID.randomUUID())),
        List.of(UUID.randomUUID()));
  }

  private Live live() {
    return Live.create(SHOP_ID, UUID.randomUUID(), LiveCategory.FASHION, 1L, "겨울 니트", null,
        NOW.plusHours(1), NOW.plusHours(2), NOW);
  }

  private static ImageUpload image(String fileName) {
    return new ImageUpload(fileName, "image/png", 100L,
        () -> new ByteArrayInputStream(new byte[0]));
  }

  private static class RecordingLock implements LiveCreateLock {

    private final List<UUID> lockedShopIds = new ArrayList<>();
    private boolean locking;

    @Override
    public <T> T execute(UUID shopId, Supplier<T> action) {
      lockedShopIds.add(shopId);
      locking = true;
      try {
        return action.get();
      } finally {
        locking = false;
      }
    }
  }

  private record BusyLock(BusinessException failure) implements LiveCreateLock {

    @Override
    public <T> T execute(UUID shopId, Supplier<T> action) {
      throw failure;
    }
  }
}
