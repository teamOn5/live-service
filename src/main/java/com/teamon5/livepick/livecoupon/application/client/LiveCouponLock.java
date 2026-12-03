package com.teamon5.livepick.livecoupon.application.client;

import java.util.UUID;
import java.util.function.Supplier;

public interface LiveCouponLock {

  <T> T execute(UUID liveUuid, Supplier<T> action);
}
