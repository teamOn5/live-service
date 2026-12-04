package com.teamon5.livepick.livestream.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

@Getter
public class LiveStream {

  private Long id;
  private final UUID liveUuid;
  private final String streamKey;
  private final String ingestUrl;
  private final String playbackUrl;
  private final String chatChannel;
  private LocalDateTime ingestCheckedAt;

  private LiveStream(UUID liveUuid, String streamKey, String ingestUrl, String playbackUrl,
      String chatChannel) {
    this.liveUuid = Objects.requireNonNull(liveUuid);
    this.streamKey = streamKey;
    this.ingestUrl = ingestUrl;
    this.playbackUrl = playbackUrl;
    this.chatChannel = chatChannel;
  }

  public static LiveStream create(UUID liveUuid, String streamKey, String ingestUrl,
      String playbackUrl, String chatChannel) {
    return new LiveStream(liveUuid, streamKey, ingestUrl, playbackUrl, chatChannel);
  }

  public static LiveStream restore(Long id, UUID liveUuid, String streamKey, String ingestUrl,
      String playbackUrl, String chatChannel, LocalDateTime ingestCheckedAt) {
    LiveStream stream = new LiveStream(liveUuid, streamKey, ingestUrl, playbackUrl,
        chatChannel);
    stream.id = id;
    stream.ingestCheckedAt = ingestCheckedAt;
    return stream;
  }

  public boolean isIngestChecked() {
    return ingestCheckedAt != null;
  }

  // 자동 취소에서 "한 번도 송출하지 않은 방송"과 구분하는 기준이라 처음 송출된 시각만 남긴다.
  public boolean markIngestChecked(LocalDateTime now) {
    if (isIngestChecked()) {
      return false;
    }
    this.ingestCheckedAt = Objects.requireNonNull(now);
    return true;
  }
}
