package com.teamon5.livepick.livereservation.infrastructure;

import com.teamon5.livepick.livereservation.domain.model.LiveReservation;

final class LiveReservationEntityMapper {

  private LiveReservationEntityMapper() {
  }

  static LiveReservationEntity toEntity(LiveReservation reservation) {
    return new LiveReservationEntity(reservation.getId(), reservation.getLiveUuid(),
        reservation.getUserId(), reservation.getCreatedAt());
  }

  static LiveReservation toDomain(LiveReservationEntity entity) {
    return LiveReservation.restore(entity.getId(), entity.getLiveUuid(), entity.getUserId(),
        entity.getCreatedAt());
  }
}
