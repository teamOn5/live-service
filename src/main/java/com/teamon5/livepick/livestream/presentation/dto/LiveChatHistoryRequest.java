package com.teamon5.livepick.livestream.presentation.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

public record LiveChatHistoryRequest(
    UUID before,
    @Positive @Max(100) Integer size) {

  private static final int DEFAULT_SIZE = 50;

  public int sizeOrDefault() {
    return size == null ? DEFAULT_SIZE : size;
  }
}
