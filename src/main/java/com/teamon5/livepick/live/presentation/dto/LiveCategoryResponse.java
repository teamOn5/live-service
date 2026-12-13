package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.application.dto.LiveCategoryResult;

public record LiveCategoryResponse(String code, String name) {

  public static LiveCategoryResponse from(LiveCategoryResult result) {
    return new LiveCategoryResponse(result.code(), result.name());
  }
}
