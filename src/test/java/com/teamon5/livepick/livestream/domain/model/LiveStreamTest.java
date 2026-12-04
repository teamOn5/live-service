package com.teamon5.livepick.livestream.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveStreamTest {

  private static final UUID LIVE_UUID = UUID.randomUUID();

  @Test
  void 생성하면_송출_정보가_그대로_기록된다() {
    LiveStream stream =
        LiveStream.create(LIVE_UUID, "key", "rtmps://ingest", "https://play", "chat-1");

    assertThat(stream.getLiveUuid()).isEqualTo(LIVE_UUID);
    assertThat(stream.getStreamKey()).isEqualTo("key");
    assertThat(stream.getIngestUrl()).isEqualTo("rtmps://ingest");
    assertThat(stream.getPlaybackUrl()).isEqualTo("https://play");
    assertThat(stream.getChatChannel()).isEqualTo("chat-1");
  }

  @Test
  void 송출_정보는_비어있어도_생성된다() {
    LiveStream stream = LiveStream.create(LIVE_UUID, null, null, null, null);

    assertThat(stream.getStreamKey()).isNull();
    assertThat(stream.getPlaybackUrl()).isNull();
  }

  @Test
  void 처음_송출되면_점검_시각을_남기고_이후에는_바꾸지_않는다() {
    LiveStream stream = LiveStream.create(LIVE_UUID, "key", null, null, null);
    LocalDateTime first = LocalDateTime.of(2099, 12, 1, 19, 50);

    assertThat(stream.isIngestChecked()).isFalse();
    assertThat(stream.markIngestChecked(first)).isTrue();
    assertThat(stream.markIngestChecked(first.plusMinutes(5))).isFalse();
    assertThat(stream.getIngestCheckedAt()).isEqualTo(first);
    assertThat(stream.isIngestChecked()).isTrue();
  }

  @Test
  void 방송_ID가_null이면_생성할_수_없다() {
    assertThatThrownBy(() -> LiveStream.create(null, "key", null, null, null))
        .isInstanceOf(NullPointerException.class);
  }
}
