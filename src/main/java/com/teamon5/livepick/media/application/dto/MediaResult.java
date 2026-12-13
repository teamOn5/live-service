package com.teamon5.livepick.media.application.dto;

import com.teamon5.livepick.media.domain.model.Media;
import java.util.UUID;

public record MediaResult(Long id, UUID mediaId, String url) {

  public static MediaResult from(Media media) {
    return new MediaResult(media.getId(), media.getMediaUuid(), media.getFullPath());
  }
}
