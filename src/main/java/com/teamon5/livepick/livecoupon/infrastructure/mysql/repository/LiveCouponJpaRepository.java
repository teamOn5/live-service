package com.teamon5.livepick.livecoupon.infrastructure.mysql.repository;

import com.teamon5.livepick.livecoupon.infrastructure.mysql.entity.LiveCouponEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveCouponJpaRepository extends JpaRepository<LiveCouponEntity, Long> {

  List<LiveCouponEntity> findAllByLiveUuid(UUID liveUuid);

  List<LiveCouponEntity> findAllByLiveUuidIn(Collection<UUID> liveUuids);

  List<LiveCouponEntity> findAllByUnlockedAtIsNull();

  Optional<LiveCouponEntity> findByLiveUuidAndShopCouponUuid(UUID liveUuid, UUID shopCouponUuid);
}
