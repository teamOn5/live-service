package com.teamon5.livepick.livereservation.presentation.dto;

import com.teamon5.livepick.livereservation.domain.model.LiveReservation;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

public record LiveReservationResponse(
    UUID liveId,
    boolean isReserved,
    OffsetDateTime reservedAt) {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  public static LiveReservationResponse from(LiveReservation reservation) {
    return new LiveReservationResponse(reservation.getLiveUuid(), true,
        reservation.getCreatedAt().atZone(LIVE_ZONE).toOffsetDateTime());
  }
}
