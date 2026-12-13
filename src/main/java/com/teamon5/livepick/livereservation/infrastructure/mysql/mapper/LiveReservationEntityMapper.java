package com.teamon5.livepick.livereservation.infrastructure.mysql.mapper;

import com.teamon5.livepick.livereservation.domain.model.LiveReservation;
import com.teamon5.livepick.livereservation.infrastructure.mysql.entity.LiveReservationEntity;

public final class LiveReservationEntityMapper {

  private LiveReservationEntityMapper() {
  }

  public static LiveReservationEntity toEntity(LiveReservation reservation) {
    return new LiveReservationEntity(reservation.getId(), reservation.getLiveUuid(),
        reservation.getUserId(), reservation.getCreatedAt());
  }

  public static LiveReservation toDomain(LiveReservationEntity entity) {
    return LiveReservation.restore(entity.getId(), entity.getLiveUuid(), entity.getUserId(),
        entity.getCreatedAt());
  }
}
