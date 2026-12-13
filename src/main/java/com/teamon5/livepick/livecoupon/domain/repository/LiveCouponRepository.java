package com.teamon5.livepick.livecoupon.domain.repository;

import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LiveCouponRepository {

  void saveAll(List<LiveCoupon> coupons);

  List<LiveCoupon> findAllByLiveUuid(UUID liveUuid);

  List<LiveCoupon> findAllByLiveUuidIn(Collection<UUID> liveUuids);

  List<LiveCoupon> findAllLocked();

  Optional<LiveCoupon> findByLiveUuidAndShopCouponUuid(UUID liveUuid, UUID shopCouponUuid);

  void delete(LiveCoupon coupon);
}
