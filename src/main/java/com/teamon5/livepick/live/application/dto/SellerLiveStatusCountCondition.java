package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.enums.LiveCategory;
import java.util.UUID;

public record SellerLiveStatusCountCondition(
    UUID shopId,
    LiveCategory category,
    String keyword) {}
