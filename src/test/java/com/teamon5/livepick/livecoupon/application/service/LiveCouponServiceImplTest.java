package com.teamon5.livepick.livecoupon.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.livecoupon.domain.exception.LiveCouponErrorCode;
import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import com.teamon5.livepick.livecoupon.domain.repository.LiveCouponRepository;
import java.time.LocalDateTime;
import java.util.List;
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
  void 요청_순서대로_노출_순서를_매기고_공개_조건은_비워서_저장한다() {
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();

    service.register(LIVE_UUID, List.of(first, second), NOW);

    ArgumentCaptor<List<LiveCoupon>> captor = ArgumentCaptor.forClass(List.class);
    verify(repository).saveAll(captor.capture());
    assertThat(captor.getValue()).extracting(LiveCoupon::getCouponId)
        .containsExactly(first, second);
    assertThat(captor.getValue()).extracting(LiveCoupon::getDisplayOrder)
        .containsExactly(0, 1);
    assertThat(captor.getValue()).extracting(LiveCoupon::getUnlockViewerCount)
        .containsOnlyNulls();
  }

  @Test
  void 같은_쿠폰이_두_번_들어오면_400() {
    UUID coupon = UUID.randomUUID();

    assertThatThrownBy(() -> service.register(LIVE_UUID, List.of(coupon, coupon), NOW))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveCouponErrorCode.DUPLICATE_LIVE_COUPON);
    verifyNoInteractions(repository);
  }

  @Test
  void 쿠폰이_5개를_넘으면_예외가_발생한다() {
    List<UUID> six = IntStream.range(0, 6).mapToObj(i -> UUID.randomUUID()).toList();

    assertThatThrownBy(() -> service.register(LIVE_UUID, six, NOW))
        .isInstanceOf(BusinessException.class);
    verifyNoInteractions(repository);
  }
}
