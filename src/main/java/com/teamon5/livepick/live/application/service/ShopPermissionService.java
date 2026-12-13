package com.teamon5.livepick.live.application.service;

import java.util.UUID;

public interface ShopPermissionService {

  void validateWritable(UUID shopId, UUID userId);
}
