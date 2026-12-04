package com.teamon5.livepick.livecoupon.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  private final LiveCouponJpaRepository liveCouponJpaRepository =
      mock(LiveCouponJpaRepository.class);
  private final LiveCouponRepository repository =
      new LiveCouponRepositoryImpl(liveCouponJpaRepository);

  @Test
  @SuppressWarnings("unchecked")
  void 도메인_모델을_엔티티로_바꿔_저장한다() {
    LiveCoupon coupon = new LiveCoupon(UUID.randomUUID(), UUID.randomUUID(), 0, NOW);

    repository.saveAll(List.of(coupon));

    ArgumentCaptor<List<LiveCouponEntity>> captor = ArgumentCaptor.forClass(List.class);
    verify(liveCouponJpaRepository).saveAll(captor.capture());
    assertThat(captor.getValue()).extracting(LiveCouponEntity::getShopCouponUuid)
        .containsExactly(coupon.getShopCouponUuid());
  }

  @Test
  void 라이브에_연결된_쿠폰을_도메인_모델로_바꿔_조회한다() {
    UUID liveUuid = UUID.randomUUID();
    UUID shopCouponUuid = UUID.randomUUID();
    when(liveCouponJpaRepository.findAllByLiveUuid(liveUuid))
        .thenReturn(List.of(new LiveCouponEntity(1L, liveUuid, shopCouponUuid, null, null, 3,
            NOW)));

    List<LiveCoupon> coupons = repository.findAllByLiveUuid(liveUuid);

    assertThat(coupons).extracting(LiveCoupon::getShopCouponUuid)
        .containsExactly(shopCouponUuid);
    assertThat(coupons).extracting(LiveCoupon::getDisplayOrder).containsExactly(3);
  }
}
