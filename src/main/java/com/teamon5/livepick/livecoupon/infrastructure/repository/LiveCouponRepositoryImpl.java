package com.teamon5.livepick.livecoupon.infrastructure.repository;

import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import com.teamon5.livepick.livecoupon.domain.repository.LiveCouponRepository;
import com.teamon5.livepick.livecoupon.infrastructure.mysql.mapper.LiveCouponEntityMapper;
import com.teamon5.livepick.livecoupon.infrastructure.mysql.repository.LiveCouponJpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LiveCouponRepositoryImpl implements LiveCouponRepository {

  private final LiveCouponJpaRepository liveCouponJpaRepository;

  @Override
  public void saveAll(List<LiveCoupon> coupons) {
    liveCouponJpaRepository.saveAll(coupons.stream()
        .map(LiveCouponEntityMapper::toEntity)
        .toList());
  }

  @Override
  public List<LiveCoupon> findAllByLiveUuid(UUID liveUuid) {
    return liveCouponJpaRepository.findAllByLiveUuid(liveUuid).stream()
        .map(LiveCouponEntityMapper::toDomain)
        .toList();
  }

  @Override
  public List<LiveCoupon> findAllLocked() {
    return liveCouponJpaRepository.findAllByUnlockedAtIsNull().stream()
        .map(LiveCouponEntityMapper::toDomain)
        .toList();
  }

  @Override
  public List<LiveCoupon> findAllByLiveUuidIn(Collection<UUID> liveUuids) {
    return liveCouponJpaRepository.findAllByLiveUuidIn(liveUuids).stream()
        .map(LiveCouponEntityMapper::toDomain)
        .toList();
  }

  @Override
  public Optional<LiveCoupon> findByLiveUuidAndShopCouponUuid(UUID liveUuid,
      UUID shopCouponUuid) {
    return liveCouponJpaRepository.findByLiveUuidAndShopCouponUuid(liveUuid, shopCouponUuid)
        .map(LiveCouponEntityMapper::toDomain);
  }

  @Override
  public void delete(LiveCoupon coupon) {
    liveCouponJpaRepository.deleteById(coupon.getId());
  }
}
