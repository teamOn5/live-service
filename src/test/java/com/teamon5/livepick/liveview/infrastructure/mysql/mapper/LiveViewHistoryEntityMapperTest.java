package com.teamon5.livepick.liveview.infrastructure.mysql.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.liveview.domain.model.LiveViewHistory;
import com.teamon5.livepick.liveview.infrastructure.mysql.entity.LiveViewHistoryEntity;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveViewHistoryEntityMapperTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  @Test
  void 시청_기록을_엔티티로_변환하면_모든_필드가_옮겨진다() {
    LiveViewHistory history = LiveViewHistory.create(UUID.randomUUID(), UUID.randomUUID(),
        UUID.randomUUID(), NOW);
    history.visit(NOW.plusMinutes(30));

    LiveViewHistoryEntity entity = LiveViewHistoryEntityMapper.toEntity(history);

    assertThat(entity.getId()).isNull();
    assertThat(entity.getUserId()).isEqualTo(history.getUserId());
    assertThat(entity.getLiveUuid()).isEqualTo(history.getLiveUuid());
    assertThat(entity.getShopId()).isEqualTo(history.getShopId());
    assertThat(entity.getFirstViewedAt()).isEqualTo(NOW);
    assertThat(entity.getLastViewedAt()).isEqualTo(NOW.plusMinutes(30));
  }

  @Test
  void 엔티티를_도메인으로_복원하면_마지막_입장_시각이_유지된다() {
    LiveViewHistoryEntity entity = new LiveViewHistoryEntity(6L, UUID.randomUUID(),
        UUID.randomUUID(), UUID.randomUUID(), NOW, NOW.plusHours(1));

    LiveViewHistory history = LiveViewHistoryEntityMapper.toDomain(entity);

    assertThat(history.getId()).isEqualTo(6L);
    assertThat(history.getFirstViewedAt()).isEqualTo(NOW);
    assertThat(history.getLastViewedAt()).isEqualTo(NOW.plusHours(1));
  }
}
