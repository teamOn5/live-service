package com.teamon5.livepick.live.presentation.dto;

import com.msa.common.core.page.PageConstants;
import com.teamon5.livepick.live.application.dto.LiveSearchCondition;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveScope;
import com.teamon5.livepick.live.domain.enums.LiveSort;
import com.teamon5.livepick.live.domain.enums.LiveStatusFilter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record LiveSearchRequest(
    LiveScope scope,
    LiveStatusFilter status,
    LiveCategory category,
    @Size(max = 20) String keyword,
    LiveSort sort,
    @PositiveOrZero Integer page,
    @Positive @Max(50) Integer size) {

  private static final int DEFAULT_SIZE = 12;

  public LiveSearchCondition toCondition(UUID userId) {
    return new LiveSearchCondition(
        userId,
        scope == null ? LiveScope.ALL : scope,
        status,
        category,
        keyword == null || keyword.isBlank() ? null : keyword.strip(),
        sort == null ? LiveSort.LATEST : sort,
        page == null ? PageConstants.DEFAULT_PAGE : page,
        size == null ? DEFAULT_SIZE : size);
  }
}
