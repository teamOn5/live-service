package com.teamon5.livepick.live.infrastructure.client;

import com.teamon5.livepick.live.domain.enums.ShopStatus;
import java.util.UUID;

// shop-service 내부 API 응답. 성공 응답은 ApiResponse로 감싸지 않는다.
public record ShopInfoResponse(UUID shopUuid, String shopName, ShopStatus shopStatus) {}
