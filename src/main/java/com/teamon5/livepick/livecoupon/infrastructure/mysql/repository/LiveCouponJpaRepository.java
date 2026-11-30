package com.teamon5.livepick.livecoupon.infrastructure.mysql.repository;

import com.teamon5.livepick.livecoupon.infrastructure.mysql.entity.LiveCouponEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveCouponJpaRepository extends JpaRepository<LiveCouponEntity, Long> {}
