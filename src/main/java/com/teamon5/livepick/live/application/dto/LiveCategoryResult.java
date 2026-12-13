package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.enums.LiveCategory;

public record LiveCategoryResult(String code, String name) {

  public static LiveCategoryResult from(LiveCategory category) {
    return new LiveCategoryResult(category.name(), category.displayName());
  }
}
