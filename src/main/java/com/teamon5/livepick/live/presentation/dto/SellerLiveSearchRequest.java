package com.teamon5.livepick.live.presentation.dto;

import com.msa.common.core.page.PageConstants;
import com.teamon5.livepick.live.application.dto.SellerLiveSearchCondition;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.SellerLiveSort;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record SellerLiveSearchRequest(
    @Parameter(description = "쉼표로 여러 개 지정 (예: RUNNING,PAUSED). 없으면 전체")
    List<LiveStatus> status,
    LiveCategory category,
    @Size(max = 20) String keyword,
    SellerLiveSort sort,
    @PositiveOrZero Integer page,
    @Positive @Max(50) Integer size) {

  public SellerLiveSearchCondition toCondition(UUID shopId) {
    return new SellerLiveSearchCondition(
        shopId,
        status == null ? List.of() : status,
        category,
        blankToNull(keyword),
        sort == null ? SellerLiveSort.LATEST : sort,
        page == null ? PageConstants.DEFAULT_PAGE : page,
        size == null ? PageConstants.DEFAULT_SIZE : size);
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.strip();
  }
}
