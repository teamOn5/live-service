package com.teamon5.livepick.livereservation.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.livereservation.domain.exception.LiveReservationErrorCode;
import com.teamon5.livepick.livereservation.domain.model.LiveReservation;
import com.teamon5.livepick.livereservation.domain.repository.LiveReservationRepository;
import com.teamon5.livepick.livereservation.infrastructure.mysql.entity.LiveReservationEntity;
import com.teamon5.livepick.livereservation.infrastructure.mysql.repository.LiveReservationJpaRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class LiveReservationRepositoryImplTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 2, 10, 0);

  private final LiveReservationJpaRepository jpaRepository =
      mock(LiveReservationJpaRepository.class);
  private final LiveReservationRepository repository =
      new LiveReservationRepositoryImpl(jpaRepository);

  @Test
  void 저장하면_생성된_ID가_채워진_예약을_반환한다() {
    LiveReservation reservation =
        LiveReservation.create(UUID.randomUUID(), UUID.randomUUID(), NOW);
    when(jpaRepository.saveAndFlush(any())).thenReturn(new LiveReservationEntity(1L,
        reservation.getLiveUuid(), reservation.getUserId(), NOW));

    LiveReservation saved = repository.save(reservation);

    assertThat(saved.getId()).isEqualTo(1L);
    assertThat(saved.getLiveUuid()).isEqualTo(reservation.getLiveUuid());
  }

  @Test
  void 유니크_제약을_위반하면_이미_예약함_409로_바꾼다() {
    when(jpaRepository.saveAndFlush(any()))
        .thenThrow(new DataIntegrityViolationException("duplicate"));

    assertThatThrownBy(() -> repository.save(
        LiveReservation.create(UUID.randomUUID(), UUID.randomUUID(), NOW)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveReservationErrorCode.ALREADY_RESERVED);
  }
}
