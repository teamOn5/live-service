package com.teamon5.livepick.media.presentation.dto;

import com.teamon5.livepick.media.application.dto.UploadUrlResult;
import java.util.Map;
import java.util.UUID;

public record UploadUrlResponse(
    UUID uploadId,
    String uploadUrl,
    String mediaKey,
    long expiresIn,
    Map<String, String> requiredHeaders
) {

  public static UploadUrlResponse from(UploadUrlResult result) {
    return new UploadUrlResponse(result.uploadId(), result.uploadUrl(), result.mediaKey(),
        result.expiresIn(), result.requiredHeaders());
  }
}
