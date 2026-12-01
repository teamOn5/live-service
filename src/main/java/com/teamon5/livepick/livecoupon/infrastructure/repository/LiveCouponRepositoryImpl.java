package com.teamon5.livepick.livecoupon.infrastructure.repository;

import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import com.teamon5.livepick.livecoupon.domain.repository.LiveCouponRepository;
import com.teamon5.livepick.livecoupon.infrastructure.mysql.mapper.LiveCouponEntityMapper;
import com.teamon5.livepick.livecoupon.infrastructure.mysql.repository.LiveCouponJpaRepository;
import java.util.List;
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
}
