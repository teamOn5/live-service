package com.teamon5.livepick.livestream.infrastructure.mysql.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.livestream.domain.model.LiveStream;
import com.teamon5.livepick.livestream.infrastructure.mysql.entity.LiveStreamEntity;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveStreamEntityMapperTest {

  @Test
  void 송출_정보를_엔티티로_변환하면_모든_필드가_옮겨진다() {
    UUID liveUuid = UUID.randomUUID();
    LiveStream stream = LiveStream.create(liveUuid, "key-1", "rtmps://ingest", "https://play",
        "live:chat:" + liveUuid);

    LiveStreamEntity entity = LiveStreamEntityMapper.toEntity(stream);

    assertThat(entity.getId()).isNull();
    assertThat(entity.getLiveUuid()).isEqualTo(liveUuid);
    assertThat(entity.getStreamKey()).isEqualTo("key-1");
    assertThat(entity.getIngestUrl()).isEqualTo("rtmps://ingest");
    assertThat(entity.getPlaybackUrl()).isEqualTo("https://play");
    assertThat(entity.getChatChannel()).isEqualTo("live:chat:" + liveUuid);
  }

  @Test
  void 엔티티를_도메인으로_복원하면_id와_송출_점검_시각이_유지된다() {
    LocalDateTime checkedAt = LocalDateTime.of(2099, 12, 1, 19, 50);
    LiveStreamEntity entity = new LiveStreamEntity(3L, UUID.randomUUID(), "key-1",
        "rtmps://ingest", "https://play", "live:chat:1", checkedAt);

    LiveStream stream = LiveStreamEntityMapper.toDomain(entity);

    assertThat(stream.getId()).isEqualTo(3L);
    assertThat(stream.getLiveUuid()).isEqualTo(entity.getLiveUuid());
    assertThat(stream.getStreamKey()).isEqualTo("key-1");
    assertThat(stream.getIngestCheckedAt()).isEqualTo(checkedAt);
  }

  @Test
  void 송출_점검_시각도_엔티티로_옮겨진다() {
    LiveStream stream = LiveStream.create(UUID.randomUUID(), "key-1", null, null, null);
    LocalDateTime checkedAt = LocalDateTime.of(2099, 12, 1, 19, 50);
    stream.markIngestChecked(checkedAt);

    assertThat(LiveStreamEntityMapper.toEntity(stream).getIngestCheckedAt()).isEqualTo(checkedAt);
  }
}
