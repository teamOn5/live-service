package com.teamon5.livepick.livecoupon.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import com.teamon5.livepick.livecoupon.domain.repository.LiveCouponRepository;
import com.teamon5.livepick.livecoupon.infrastructure.mysql.entity.LiveCouponEntity;
import com.teamon5.livepick.livecoupon.infrastructure.mysql.repository.LiveCouponJpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LiveCouponRepositoryImplTest {

  private final LiveCouponJpaRepository liveCouponJpaRepository =
      mock(LiveCouponJpaRepository.class);
  private final LiveCouponRepository repository =
      new LiveCouponRepositoryImpl(liveCouponJpaRepository);

  @Test
  @SuppressWarnings("unchecked")
  void 도메인_모델을_엔티티로_바꿔_저장한다() {
    LiveCoupon coupon = new LiveCoupon(UUID.randomUUID(), UUID.randomUUID(), 0,
        LocalDateTime.of(2026, 12, 1, 9, 0));

    repository.saveAll(List.of(coupon));

    ArgumentCaptor<List<LiveCouponEntity>> captor = ArgumentCaptor.forClass(List.class);
    verify(liveCouponJpaRepository).saveAll(captor.capture());
    assertThat(captor.getValue()).extracting(LiveCouponEntity::getCouponId)
        .containsExactly(coupon.getCouponId());
  }
}
