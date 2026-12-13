package com.teamon5.livepick.livecoupon.infrastructure.mysql.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import com.teamon5.livepick.livecoupon.infrastructure.mysql.entity.LiveCouponEntity;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveCouponEntityMapperTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  @Test
  void 쿠폰을_엔티티로_변환하면_모든_필드가_옮겨진다() {
    LiveCoupon coupon = new LiveCoupon(UUID.randomUUID(), UUID.randomUUID(), 1, NOW);

    LiveCouponEntity entity = LiveCouponEntityMapper.toEntity(coupon);

    assertThat(entity.getId()).isNull();
    assertThat(entity.getLiveUuid()).isEqualTo(coupon.getLiveUuid());
    assertThat(entity.getShopCouponUuid()).isEqualTo(coupon.getShopCouponUuid());
    assertThat(entity.getUnlockViewerCount()).isNull();
    assertThat(entity.getUnlockedAt()).isNull();
    assertThat(entity.getDisplayOrder()).isEqualTo(1);
    assertThat(entity.getUpdatedAt()).isEqualTo(NOW);
  }

  @Test
  void 엔티티를_도메인으로_복원하면_모든_필드가_유지된다() {
    LocalDateTime unlockedAt = NOW.plusMinutes(20);
    LiveCouponEntity entity = new LiveCouponEntity(5L, UUID.randomUUID(), UUID.randomUUID(),
        1000, unlockedAt, 1, NOW);

    LiveCoupon coupon = LiveCouponEntityMapper.toDomain(entity);

    assertThat(coupon.getId()).isEqualTo(5L);
    assertThat(coupon.getLiveUuid()).isEqualTo(entity.getLiveUuid());
    assertThat(coupon.getShopCouponUuid()).isEqualTo(entity.getShopCouponUuid());
    assertThat(coupon.getUnlockViewerCount()).isEqualTo(1000);
    assertThat(coupon.getUnlockedAt()).isEqualTo(unlockedAt);
    assertThat(coupon.getDisplayOrder()).isEqualTo(1);
    assertThat(coupon.getUpdatedAt()).isEqualTo(NOW);
  }
}
