package com.teamon5.livepick.livereservation.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.livereservation.domain.exception.LiveReservationErrorCode;
import com.teamon5.livepick.livereservation.domain.model.LiveReservation;
import com.teamon5.livepick.livereservation.domain.repository.LiveReservationRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LiveReservationCommandServiceImpl implements LiveReservationCommandService {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  private final LiveQueryService liveQueryService;
  private final LiveReservationRepository liveReservationRepository;

  @Override
  @Transactional
  public LiveReservation reserve(UUID liveUuid, UUID userId) {
    requireLogin(userId);
    requireWaiting(liveUuid);
    requireNotReserved(liveUuid, userId);
    return liveReservationRepository.save(
        LiveReservation.create(liveUuid, userId, LocalDateTime.now(LIVE_ZONE)));
  }

  @Override
  @Transactional
  public void cancel(UUID liveUuid, UUID userId) {
    requireLogin(userId);
    requireWaiting(liveUuid);
    if (!liveReservationRepository.deleteByLiveUuidAndUserId(liveUuid, userId)) {
      throw new BusinessException(LiveReservationErrorCode.RESERVATION_NOT_FOUND);
    }
  }

  private void requireLogin(UUID userId) {
    if (userId == null) {
      throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
    }
  }

  private void requireWaiting(UUID liveUuid) {
    if (!liveQueryService.isWaiting(liveUuid)) {
      throw new BusinessException(LiveReservationErrorCode.RESERVATION_NOT_ALLOWED);
    }
  }

  private void requireNotReserved(UUID liveUuid, UUID userId) {
    if (liveReservationRepository.existsByLiveUuidAndUserId(liveUuid, userId)) {
      throw new BusinessException(LiveReservationErrorCode.ALREADY_RESERVED);
    }
  }
}
