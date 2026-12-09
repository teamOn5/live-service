package com.teamon5.livepick.livereservation.infrastructure.repository;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.livereservation.domain.exception.LiveReservationErrorCode;
import com.teamon5.livepick.livereservation.domain.model.LiveReservation;
import com.teamon5.livepick.livereservation.domain.repository.LiveReservationRepository;
import com.teamon5.livepick.livereservation.infrastructure.mysql.mapper.LiveReservationEntityMapper;
import com.teamon5.livepick.livereservation.infrastructure.mysql.repository.LiveReservationJpaRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LiveReservationRepositoryImpl implements LiveReservationRepository {

  private final LiveReservationJpaRepository liveReservationJpaRepository;

  // 동시에 들어온 중복 예약은 exists 확인을 함께 통과하므로 (live_uuid, user_id) 유니크 제약으로 막는다.
  // 제약 위반이 이 자리에서 드러나도록 바로 flush한다.
  @Override
  public LiveReservation save(LiveReservation reservation) {
    try {
      return LiveReservationEntityMapper.toDomain(liveReservationJpaRepository.saveAndFlush(
          LiveReservationEntityMapper.toEntity(reservation)));
    } catch (DataIntegrityViolationException e) {
      throw new BusinessException(LiveReservationErrorCode.ALREADY_RESERVED, e);
    }
  }

  @Override
  public List<UUID> findLiveUuidsByUserId(UUID userId) {
    return liveReservationJpaRepository.findLiveUuidsByUserId(userId);
  }

  @Override
  public boolean existsByLiveUuidAndUserId(UUID liveUuid, UUID userId) {
    return liveReservationJpaRepository.existsByLiveUuidAndUserId(liveUuid, userId);
  }

  @Override
  public boolean deleteByLiveUuidAndUserId(UUID liveUuid, UUID userId) {
    return liveReservationJpaRepository.deleteByLiveUuidAndUserId(liveUuid, userId) > 0;
  }

  @Override
  public List<UUID> findUserIdsByLiveUuid(UUID liveUuid) {
    return liveReservationJpaRepository.findUserIdsByLiveUuid(liveUuid);
  }
}
