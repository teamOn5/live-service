package com.teamon5.livepick.media.application.dto;

import org.springframework.core.io.InputStreamSource;

public record ImageUpload(String fileName, String contentType, Long size,
    InputStreamSource content) {
}
