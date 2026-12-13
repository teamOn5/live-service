package com.teamon5.livepick.livecoupon.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.livecoupon.domain.exception.LiveCouponErrorCode;
import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import com.teamon5.livepick.livecoupon.domain.repository.LiveCouponRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LiveCouponServiceImplTest {

  private static final UUID LIVE_UUID = UUID.randomUUID();
  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  private final LiveCouponRepository repository = mock(LiveCouponRepository.class);
  private final LiveCouponService service = new LiveCouponServiceImpl(repository);

  @Test
  @SuppressWarnings("unchecked")
  void 등록하면_요청_순서대로_노출_순서를_매겨_저장한다() {
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();

    service.register(LIVE_UUID, List.of(first, second), NOW);

    ArgumentCaptor<List<LiveCoupon>> captor = ArgumentCaptor.forClass(List.class);
    verify(repository).saveAll(captor.capture());
    assertThat(captor.getValue()).extracting(LiveCoupon::getShopCouponUuid)
        .containsExactly(first, second);
    assertThat(captor.getValue()).extracting(LiveCoupon::getDisplayOrder)
        .containsExactly(0, 1);
    assertThat(captor.getValue()).extracting(LiveCoupon::getUpdatedAt)
        .containsOnly(NOW);
  }

  @Test
  void 등록할_때_같은_쿠폰이_두_번_들어오면_400() {
    UUID coupon = UUID.randomUUID();

    assertThatThrownBy(() -> service.register(LIVE_UUID, List.of(coupon, coupon), NOW))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveCouponErrorCode.DUPLICATE_LIVE_COUPON);
    verifyNoInteractions(repository);
  }

  @Test
  void 등록할_때_쿠폰이_5개를_넘으면_예외가_발생한다() {
    assertThatThrownBy(() -> service.register(LIVE_UUID, randomCoupons(6), NOW))
        .isInstanceOf(BusinessException.class);
    verifyNoInteractions(repository);
  }

  @Test
  void 추가하면_연결된_쿠폰의_마지막_순서_다음부터_노출_순서를_매기고_추가한_쿠폰만_반환한다() {
    when(repository.findAllByLiveUuid(LIVE_UUID))
        .thenReturn(List.of(linked(UUID.randomUUID(), 0), linked(UUID.randomUUID(), 3)));
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();

    List<LiveCoupon> added = service.add(LIVE_UUID, List.of(first, second));

    assertThat(added).extracting(LiveCoupon::getShopCouponUuid).containsExactly(first, second);
    assertThat(added).extracting(LiveCoupon::getDisplayOrder).containsExactly(4, 5);
    verify(repository).saveAll(added);
  }

  @Test
  void 연결된_쿠폰이_없으면_노출_순서는_0부터_매긴다() {
    when(repository.findAllByLiveUuid(LIVE_UUID)).thenReturn(List.of());

    List<LiveCoupon> added = service.add(LIVE_UUID, randomCoupons(2));

    assertThat(added).extracting(LiveCoupon::getDisplayOrder).containsExactly(0, 1);
  }

  @Test
  void 추가할_때_요청_안에_같은_쿠폰이_있으면_400() {
    UUID coupon = UUID.randomUUID();

    assertThatThrownBy(() -> service.add(LIVE_UUID, List.of(coupon, coupon)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveCouponErrorCode.DUPLICATE_LIVE_COUPON);
    verifyNoInteractions(repository);
  }

  @Test
  void 이미_연결된_쿠폰을_추가하면_409() {
    UUID coupon = UUID.randomUUID();
    when(repository.findAllByLiveUuid(LIVE_UUID)).thenReturn(List.of(linked(coupon, 0)));

    assertThatThrownBy(() -> service.add(LIVE_UUID, List.of(UUID.randomUUID(), coupon)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.DUPLICATE_LIVE_ITEM);
    verify(repository, never()).saveAll(any());
  }

  @Test
  void 연결된_쿠폰과_합쳐_5개를_넘으면_409() {
    when(repository.findAllByLiveUuid(LIVE_UUID)).thenReturn(IntStream.range(0, 4)
        .mapToObj(i -> linked(UUID.randomUUID(), i))
        .toList());

    assertThatThrownBy(() -> service.add(LIVE_UUID, randomCoupons(2)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveCouponErrorCode.LIVE_COUPON_LIMIT_EXCEEDED);
    verify(repository, never()).saveAll(any());
  }

  @Test
  void 연결된_쿠폰과_합쳐_정확히_5개면_추가된다() {
    when(repository.findAllByLiveUuid(LIVE_UUID)).thenReturn(IntStream.range(0, 4)
        .mapToObj(i -> linked(UUID.randomUUID(), i))
        .toList());

    assertThat(service.add(LIVE_UUID, randomCoupons(1))).hasSize(1);
  }

  @Test
  void 삭제하면_라이브에_연결된_쿠폰을_저장소에서_지운다() {
    UUID coupon = UUID.randomUUID();
    LiveCoupon linked = linked(coupon, 0);
    when(repository.findByLiveUuidAndShopCouponUuid(LIVE_UUID, coupon))
        .thenReturn(Optional.of(linked));

    service.remove(LIVE_UUID, coupon);

    verify(repository).delete(linked);
  }

  @Test
  void 삭제할_때_라이브에_연결되지_않은_쿠폰이면_404() {
    UUID coupon = UUID.randomUUID();
    when(repository.findByLiveUuidAndShopCouponUuid(LIVE_UUID, coupon))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.remove(LIVE_UUID, coupon))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.NOT_FOUND);
    verify(repository, never()).delete(any());
  }

  @Test
  @SuppressWarnings("unchecked")
  void 시청자_수가_기준에_닿으면_공개_시각을_기록하고_저장한다() {
    UUID coupon = UUID.randomUUID();
    when(repository.findAllByLiveUuid(LIVE_UUID)).thenReturn(List.of(linked(coupon, 0)));

    service.unlockReached(LIVE_UUID, Map.of(coupon, 3), 3, NOW);

    ArgumentCaptor<List<LiveCoupon>> captor = ArgumentCaptor.forClass(List.class);
    verify(repository).saveAll(captor.capture());
    assertThat(captor.getValue()).singleElement().satisfies(saved -> {
      assertThat(saved.getUnlockViewerCount()).isEqualTo(3);
      assertThat(saved.getUnlockedAt()).isEqualTo(NOW);
    });
  }

  @Test
  void 시청자_수가_기준에_못_닿으면_기준값만_저장하고_공개하지_않는다() {
    UUID coupon = UUID.randomUUID();
    when(repository.findAllByLiveUuid(LIVE_UUID)).thenReturn(List.of(linked(coupon, 0)));

    service.unlockReached(LIVE_UUID, Map.of(coupon, 10), 9, NOW);

    ArgumentCaptor<List<LiveCoupon>> captor = ArgumentCaptor.forClass(List.class);
    verify(repository).saveAll(captor.capture());
    assertThat(captor.getValue()).singleElement().satisfies(saved -> {
      assertThat(saved.getUnlockViewerCount()).isEqualTo(10);
      assertThat(saved.getUnlockedAt()).isNull();
    });
  }

  @Test
  void 기준값을_모르고_조회도_안_되면_저장하지_않는다() {
    UUID coupon = UUID.randomUUID();
    when(repository.findAllByLiveUuid(LIVE_UUID)).thenReturn(List.of(linked(coupon, 0)));

    service.unlockReached(LIVE_UUID, Map.of(), 100, NOW);

    verify(repository, never()).saveAll(any());
  }

  @Test
  void 이미_공개된_쿠폰은_다시_판정하지_않는다() {
    UUID coupon = UUID.randomUUID();
    LiveCoupon unlocked = LiveCoupon.restore(2L, LIVE_UUID, coupon, 3, NOW, 0, NOW);
    when(repository.findAllByLiveUuid(LIVE_UUID)).thenReturn(List.of(unlocked));

    service.unlockReached(LIVE_UUID, Map.of(coupon, 1), 100, NOW);

    verify(repository, never()).saveAll(any());
  }

  private LiveCoupon linked(UUID shopCouponUuid, int displayOrder) {
    return LiveCoupon.restore(1L, LIVE_UUID, shopCouponUuid, null, null, displayOrder, NOW);
  }

  private List<UUID> randomCoupons(int count) {
    return IntStream.range(0, count).mapToObj(i -> UUID.randomUUID()).toList();
  }
}
