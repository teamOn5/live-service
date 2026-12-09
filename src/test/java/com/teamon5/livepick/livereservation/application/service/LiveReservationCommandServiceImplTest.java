package com.teamon5.livepick.livereservation.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.livereservation.domain.exception.LiveReservationErrorCode;
import com.teamon5.livepick.livereservation.domain.model.LiveReservation;
import com.teamon5.livepick.livereservation.domain.repository.LiveReservationRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveReservationCommandServiceImplTest {

  private static final UUID LIVE_UUID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();

  private final LiveQueryService liveQueryService = mock(LiveQueryService.class);
  private final LiveReservationRepository repository = mock(LiveReservationRepository.class);
  private final LiveReservationCommandService service =
      new LiveReservationCommandServiceImpl(liveQueryService, repository);

  @Test
  void 방송_대기_중인_라이브를_예약하면_저장한_예약을_반환한다() {
    when(liveQueryService.isWaiting(LIVE_UUID)).thenReturn(true);
    when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    LiveReservation result = service.reserve(LIVE_UUID, USER_ID);

    assertThat(result.getLiveUuid()).isEqualTo(LIVE_UUID);
    assertThat(result.getUserId()).isEqualTo(USER_ID);
    assertThat(result.getCreatedAt()).isNotNull();
  }

  @Test
  void 비로그인이면_401() {
    assertThatThrownBy(() -> service.reserve(LIVE_UUID, null))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.UNAUTHORIZED);
    verifyNoInteractions(liveQueryService, repository);
  }

  @Test
  void 라이브가_없으면_404() {
    when(liveQueryService.isWaiting(LIVE_UUID))
        .thenThrow(new BusinessException(LiveErrorCode.LIVE_NOT_FOUND));

    assertThatThrownBy(() -> service.reserve(LIVE_UUID, USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
    verifyNoInteractions(repository);
  }

  @Test
  void 방송_대기_중이_아니면_409() {
    when(liveQueryService.isWaiting(LIVE_UUID)).thenReturn(false);

    assertThatThrownBy(() -> service.reserve(LIVE_UUID, USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveReservationErrorCode.RESERVATION_NOT_ALLOWED);
    verifyNoInteractions(repository);
  }

  @Test
  void 이미_예약했으면_저장하지_않고_409() {
    when(liveQueryService.isWaiting(LIVE_UUID)).thenReturn(true);
    when(repository.existsByLiveUuidAndUserId(LIVE_UUID, USER_ID)).thenReturn(true);

    assertThatThrownBy(() -> service.reserve(LIVE_UUID, USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveReservationErrorCode.ALREADY_RESERVED);
    verify(repository, never()).save(any());
  }

  @Test
  void 방송_대기_중이고_예약이_있으면_예약을_삭제한다() {
    when(liveQueryService.isWaiting(LIVE_UUID)).thenReturn(true);
    when(repository.deleteByLiveUuidAndUserId(LIVE_UUID, USER_ID)).thenReturn(true);

    service.cancel(LIVE_UUID, USER_ID);

    verify(repository).deleteByLiveUuidAndUserId(LIVE_UUID, USER_ID);
  }

  @Test
  void 비로그인이면_취소하지_않고_401() {
    assertThatThrownBy(() -> service.cancel(LIVE_UUID, null))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.UNAUTHORIZED);
    verifyNoInteractions(liveQueryService, repository);
  }

  @Test
  void 방송_대기_중이_아니면_삭제하지_않고_409() {
    when(liveQueryService.isWaiting(LIVE_UUID)).thenReturn(false);

    assertThatThrownBy(() -> service.cancel(LIVE_UUID, USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveReservationErrorCode.RESERVATION_NOT_ALLOWED);
    verifyNoInteractions(repository);
  }

  @Test
  void 예약한_적이_없으면_404() {
    when(liveQueryService.isWaiting(LIVE_UUID)).thenReturn(true);
    when(repository.deleteByLiveUuidAndUserId(LIVE_UUID, USER_ID)).thenReturn(false);

    assertThatThrownBy(() -> service.cancel(LIVE_UUID, USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveReservationErrorCode.RESERVATION_NOT_FOUND);
  }
}
