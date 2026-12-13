package com.teamon5.livepick.livereservation.infrastructure.mysql.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.livereservation.domain.model.LiveReservation;
import com.teamon5.livepick.livereservation.infrastructure.mysql.entity.LiveReservationEntity;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveReservationEntityMapperTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  @Test
  void 예약을_엔티티로_변환하면_모든_필드가_옮겨진다() {
    LiveReservation reservation = LiveReservation.create(UUID.randomUUID(), UUID.randomUUID(),
        NOW);

    LiveReservationEntity entity = LiveReservationEntityMapper.toEntity(reservation);

    assertThat(entity.getId()).isNull();
    assertThat(entity.getLiveUuid()).isEqualTo(reservation.getLiveUuid());
    assertThat(entity.getUserId()).isEqualTo(reservation.getUserId());
    assertThat(entity.getCreatedAt()).isEqualTo(NOW);
  }

  @Test
  void 엔티티를_도메인으로_복원하면_id가_유지된다() {
    LiveReservationEntity entity = new LiveReservationEntity(8L, UUID.randomUUID(),
        UUID.randomUUID(), NOW);

    LiveReservation reservation = LiveReservationEntityMapper.toDomain(entity);

    assertThat(reservation.getId()).isEqualTo(8L);
    assertThat(reservation.getLiveUuid()).isEqualTo(entity.getLiveUuid());
    assertThat(reservation.getUserId()).isEqualTo(entity.getUserId());
  }
}
