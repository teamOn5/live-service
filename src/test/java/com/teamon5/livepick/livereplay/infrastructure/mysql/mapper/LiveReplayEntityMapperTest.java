package com.teamon5.livepick.livereplay.infrastructure.mysql.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.livereplay.domain.enums.ReplayStatus;
import com.teamon5.livepick.livereplay.domain.model.LiveReplay;
import com.teamon5.livepick.livereplay.infrastructure.mysql.entity.LiveReplayEntity;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveReplayEntityMapperTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  @Test
  void 다시보기를_엔티티로_변환하면_모든_필드가_옮겨진다() {
    LiveReplay replay = LiveReplay.create(UUID.randomUUID(), NOW);

    LiveReplayEntity entity = LiveReplayEntityMapper.toEntity(replay);

    assertThat(entity.getId()).isNull();
    assertThat(entity.getLiveUuid()).isEqualTo(replay.getLiveUuid());
    assertThat(entity.getStatus()).isEqualTo(ReplayStatus.PROCESSING);
    assertThat(entity.getRetryCount()).isZero();
    assertThat(entity.getVideoMediaId()).isNull();
    assertThat(entity.getCreatedAt()).isEqualTo(NOW);
  }

  @Test
  void 엔티티를_도메인으로_복원하면_처리_상태가_유지된다() {
    LocalDateTime readyAt = NOW.plusHours(1);
    LiveReplayEntity entity = new LiveReplayEntity(2L, UUID.randomUUID(), 9L,
        ReplayStatus.READY, 1, 3600, NOW, readyAt);

    LiveReplay replay = LiveReplayEntityMapper.toDomain(entity);

    assertThat(replay.getId()).isEqualTo(2L);
    assertThat(replay.getVideoMediaId()).isEqualTo(9L);
    assertThat(replay.getStatus()).isEqualTo(ReplayStatus.READY);
    assertThat(replay.getRetryCount()).isEqualTo(1);
    assertThat(replay.getDurationSec()).isEqualTo(3600);
    assertThat(replay.getReadyAt()).isEqualTo(readyAt);
  }
}
