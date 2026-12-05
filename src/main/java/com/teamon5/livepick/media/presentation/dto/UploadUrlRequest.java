package com.teamon5.livepick.media.presentation.dto;

import com.teamon5.livepick.media.application.dto.UploadUrlCommand;
import com.teamon5.livepick.media.domain.enums.MediaPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record UploadUrlRequest(
    @NotBlank String originalFileName,
    @NotBlank String contentType,
    @NotNull @Positive Long fileSize,
    @NotNull MediaPurpose purpose
) {

  public UploadUrlCommand toCommand() {
    return new UploadUrlCommand(originalFileName, contentType, fileSize, purpose);
  }
}
