package com.teamon5.livepick.media.presentation.dto;

import com.teamon5.livepick.media.application.dto.MediaCompleteResult;
import com.teamon5.livepick.media.domain.enums.MediaPurpose;
import java.time.LocalDateTime;
import java.util.UUID;

public record MediaCompleteResponse(
    UUID mediaId,
    String mediaKey,
    String fileUrl,
    String originalFileName,
    String contentType,
    long fileSize,
    MediaPurpose purpose,
    LocalDateTime createdAt
) {

  public static MediaCompleteResponse from(MediaCompleteResult result) {
    return new MediaCompleteResponse(result.mediaId(), result.mediaKey(), result.fileUrl(),
        result.originalFileName(), result.contentType(), result.fileSize(), result.purpose(),
        result.createdAt());
  }
}
