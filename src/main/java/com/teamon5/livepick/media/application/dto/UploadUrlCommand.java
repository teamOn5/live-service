package com.teamon5.livepick.media.application.dto;

import com.teamon5.livepick.media.domain.enums.MediaPurpose;

public record UploadUrlCommand(String originalFileName, String contentType, Long fileSize,
    MediaPurpose purpose) {
}
