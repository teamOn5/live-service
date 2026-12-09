package com.teamon5.livepick.livereservation.application.service;

import com.teamon5.livepick.livereservation.domain.model.LiveReservation;
import java.util.UUID;

public interface LiveReservationCommandService {

  LiveReservation reserve(UUID liveUuid, UUID userId);

  void cancel(UUID liveUuid, UUID userId);
}
