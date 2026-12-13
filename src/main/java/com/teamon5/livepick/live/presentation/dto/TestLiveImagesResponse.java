package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.application.dto.LiveImagesResult;
import com.teamon5.livepick.media.application.dto.MediaResult;
import java.util.List;
import java.util.UUID;

public record TestLiveImagesResponse(UUID liveId, Image thumbnail, List<Host> hosts) {

  public static TestLiveImagesResponse from(LiveImagesResult result) {
    return new TestLiveImagesResponse(result.liveId(), Image.from(result.thumbnail()),
        result.hosts().stream()
            .map(host -> new Host(host.nickname(), Image.from(host.profileImage())))
            .toList());
  }

  public record Image(UUID mediaId, String url) {

    private static Image from(MediaResult media) {
      return media == null ? null : new Image(media.mediaId(), media.url());
    }
  }

  public record Host(String nickname, Image profileImage) {
  }
}
