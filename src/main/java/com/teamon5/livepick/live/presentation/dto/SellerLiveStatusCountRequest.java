package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.application.dto.SellerLiveStatusCountCondition;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record SellerLiveStatusCountRequest(
    LiveCategory category,
    @Size(max = 20) String keyword) {

  public SellerLiveStatusCountCondition toCondition(UUID shopId) {
    return new SellerLiveStatusCountCondition(shopId, category, normalizeKeyword(keyword));
  }

  private static String normalizeKeyword(String value) {
    return value == null || value.isBlank() ? null : value.strip();
  }
}
