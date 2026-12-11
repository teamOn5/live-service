package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.enums.ShopStatus;
import java.util.UUID;

public record ShopInfo(UUID shopUuid, String shopName, ShopStatus shopStatus) {}
