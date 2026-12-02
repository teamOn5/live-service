package com.teamon5.livepick.media.presentation.dto;

import com.teamon5.livepick.media.application.dto.MediaResult;
import java.util.UUID;

public record TestMediaImageResponse(UUID mediaId, String url) {

  public static TestMediaImageResponse from(MediaResult media) {
    return new TestMediaImageResponse(media.mediaId(), media.url());
  }
}
