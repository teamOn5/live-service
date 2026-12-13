package com.teamon5.livepick.liveproduct.application.client;

import java.util.UUID;
import java.util.function.Supplier;

public interface LiveProductLock {

  <T> T execute(UUID liveUuid, Supplier<T> action);
}
