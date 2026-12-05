package com.teamon5.livepick.media.application.dto;

import java.util.Map;
import java.util.UUID;

public record UploadUrlResult(UUID uploadId, String uploadUrl, String mediaKey, long expiresIn,
    Map<String, String> requiredHeaders) {
}
