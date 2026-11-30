package com.teamon5.livepick.live.domain.model;

import com.teamon5.livepick.live.domain.enums.ReservationStatus;
import java.time.Instant;
import java.util.UUID;

public record LiveReservationRead(
    UUID userUuid,
    UUID liveUuid,
    Instant reservedAt,
    ReservationStatus status) {}
