package com.teamon5.livepick.media.application.dto;

import com.teamon5.livepick.media.domain.enums.MediaPurpose;
import com.teamon5.livepick.media.domain.model.Media;
import java.time.LocalDateTime;
import java.util.UUID;

public record MediaCompleteResult(UUID mediaId, String mediaKey, String fileUrl,
    String originalFileName, String contentType, long fileSize, MediaPurpose purpose,
    LocalDateTime createdAt) {

  public static MediaCompleteResult from(Media media) {
    return new MediaCompleteResult(media.getMediaUuid(), media.getFileName(), media.getFullPath(),
        media.getName(), media.getFileType(), media.getFileSize(), media.getPurpose(),
        media.getCreatedAt());
  }
}
