package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveScope;
import com.teamon5.livepick.live.domain.enums.LiveSort;
import com.teamon5.livepick.live.domain.enums.LiveStatusFilter;
import java.util.UUID;

public record LiveSearchCondition(
    UUID userId,
    LiveScope scope,
    LiveStatusFilter status,
    LiveCategory category,
    String keyword,
    LiveSort sort,
    int page,
    int size) {}
