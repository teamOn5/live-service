package com.teamon5.livepick.live.application.client;

import java.util.UUID;
import java.util.function.Supplier;

public interface LiveCreateLock {

  <T> T execute(UUID shopId, Supplier<T> action);
}
