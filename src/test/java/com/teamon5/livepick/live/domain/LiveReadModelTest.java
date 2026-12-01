package com.teamon5.livepick.live.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Coupon;
import com.teamon5.livepick.livecoupon.domain.enums.DiscountType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveReadModelTest {

  private static final Instant NOW = Instant.parse("2026-12-01T11:00:00Z");

  @Test
  void 정액_쿠폰은_할인_금액을_정률_쿠폰은_최대_할인_금액을_쓴다() {
    assertThat(coupon(DiscountType.AMOUNT, 3000L, null, true).discountAmount()).isEqualTo(3000L);
    assertThat(coupon(DiscountType.PERCENT, 10L, 5000L, true).discountAmount()).isEqualTo(5000L);
  }

  @Test
  void 공개된_쿠폰_중_정액과_정률을_통틀어_가장_큰_할인_금액을_반환한다() {
    LiveReadModel live = live(List.of(
        coupon(DiscountType.AMOUNT, 3000L, null, true),
        coupon(DiscountType.PERCENT, 10L, 10000L, true),
        coupon(DiscountType.AMOUNT, 7000L, null, true)));

    assertThat(live.maxCouponDiscountAmount()).isEqualTo(10000L);
  }

  @Test
  void 공개되지_않은_쿠폰과_최대_할인_금액이_없는_정률_쿠폰은_제외한다() {
    LiveReadModel live = live(List.of(
        coupon(DiscountType.AMOUNT, 20000L, null, false),
        coupon(DiscountType.PERCENT, 50L, null, true),
        coupon(DiscountType.AMOUNT, 2000L, null, true)));

    assertThat(live.maxCouponDiscountAmount()).isEqualTo(2000L);
  }

  @Test
  void 공개된_쿠폰이_없으면_null을_반환한다() {
    assertThat(live(List.of()).maxCouponDiscountAmount()).isNull();
    assertThat(live(null).maxCouponDiscountAmount()).isNull();
    assertThat(live(List.of(coupon(DiscountType.AMOUNT, 3000L, null, false)))
        .maxCouponDiscountAmount()).isNull();
  }

  @Test
  void 방송_중과_일시_정지_상태만_방송_중으로_본다() {
    assertThat(liveWithStatus(LiveStatus.RUNNING).onAir()).isTrue();
    assertThat(liveWithStatus(LiveStatus.PAUSED).onAir()).isTrue();
    assertThat(liveWithStatus(LiveStatus.CREATED).onAir()).isFalse();
    assertThat(liveWithStatus(LiveStatus.TERMINATED).onAir()).isFalse();
    assertThat(liveWithStatus(LiveStatus.CANCELED).onAir()).isFalse();
  }

  private Coupon coupon(DiscountType type, long value, Long maxDiscountAmount, boolean unlocked) {
    return new Coupon(UUID.randomUUID(), "라이브 쿠폰", type, value, maxDiscountAmount, 0L,
        NOW.plusSeconds(86400), 0, unlocked, unlocked ? NOW : null);
  }

  private LiveReadModel live(List<Coupon> coupons) {
    return live(LiveStatus.RUNNING, coupons);
  }

  private LiveReadModel liveWithStatus(LiveStatus status) {
    return live(status, List.of());
  }

  private LiveReadModel live(LiveStatus status, List<Coupon> coupons) {
    return new LiveReadModel(UUID.randomUUID(), status, null, null, "겨울 니트",
        null, null, null, List.of(), NOW, NOW.plusSeconds(3600), NOW.plusSeconds(600), null,
        null, null, null, List.of(), List.of(), coupons, false, true, null, null, null, null,
        null, 0L, 0L, false, 0L, null, NOW, NOW);
  }
}
