package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.media.application.dto.MediaResult;
import java.util.List;
import java.util.UUID;

public record LiveImagesResult(UUID liveId, MediaResult thumbnail, List<HostImage> hosts) {

  public record HostImage(String nickname, MediaResult profileImage) {
  }
}
