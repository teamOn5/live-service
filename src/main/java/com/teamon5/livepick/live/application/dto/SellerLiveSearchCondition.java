package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.SellerLiveSort;
import java.util.List;
import java.util.UUID;

public record SellerLiveSearchCondition(
    UUID shopId,
    List<LiveStatus> statuses,
    LiveCategory category,
    String keyword,
    SellerLiveSort sort,
    int page,
    int size) {}
