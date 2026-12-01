package com.teamon5.livepick.livecoupon.domain.repository;

import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import java.util.List;

public interface LiveCouponRepository {

  void saveAll(List<LiveCoupon> coupons);
}
