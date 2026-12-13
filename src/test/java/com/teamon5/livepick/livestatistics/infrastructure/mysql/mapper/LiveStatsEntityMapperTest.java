package com.teamon5.livepick.livestatistics.infrastructure.mysql.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.livestatistics.domain.model.LiveStats;
import com.teamon5.livepick.livestatistics.infrastructure.mysql.entity.LiveStatsEntity;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveStatsEntityMapperTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  @Test
  void 통계를_엔티티로_변환하면_집계_수치가_옮겨진다() {
    LiveStats stats = LiveStats.create(UUID.randomUUID(), 120, 800, 3000, NOW);

    LiveStatsEntity entity = LiveStatsEntityMapper.toEntity(stats);

    assertThat(entity.getLiveUuid()).isEqualTo(stats.getLiveUuid());
    assertThat(entity.getPeakViewerCount()).isEqualTo(120);
    assertThat(entity.getUniqueViewerCount()).isEqualTo(800);
    assertThat(entity.getChatCount()).isEqualTo(3000);
    assertThat(entity.getFinalizedAt()).isEqualTo(NOW);
  }

  @Test
  void 엔티티를_도메인으로_복원하면_집계_수치가_유지된다() {
    LiveStatsEntity entity = new LiveStatsEntity(UUID.randomUUID(), 120, 800, 3000, NOW);

    LiveStats stats = LiveStatsEntityMapper.toDomain(entity);

    assertThat(stats.getLiveUuid()).isEqualTo(entity.getLiveUuid());
    assertThat(stats.getPeakViewerCount()).isEqualTo(120);
    assertThat(stats.getUniqueViewerCount()).isEqualTo(800);
    assertThat(stats.getChatCount()).isEqualTo(3000);
    assertThat(stats.getFinalizedAt()).isEqualTo(NOW);
  }
}
