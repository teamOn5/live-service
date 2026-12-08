package com.teamon5.livepick.liveview.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.liveview.application.dto.ViewerEnterResult;
import com.teamon5.livepick.liveview.domain.enums.OutboxStatus;
import com.teamon5.livepick.liveview.domain.model.LiveViewerOutbox;
import com.teamon5.livepick.liveview.domain.repository.LiveViewerOutboxRepository;
import com.teamon5.livepick.liveview.domain.repository.ViewerSessionRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveViewerSessionServiceImplTest {

  private static final UUID LIVE_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();
  private static final String DEVICE_ID = "device-1";

  private final LiveQueryService liveQueryService = mock(LiveQueryService.class);
  private final ViewerSessionRepository viewerSessionRepository =
      mock(ViewerSessionRepository.class);
  private final LiveViewerOutboxRepository liveViewerOutboxRepository =
      mock(LiveViewerOutboxRepository.class);
  private final LiveViewerSessionServiceImpl service = new LiveViewerSessionServiceImpl(
      liveQueryService, viewerSessionRepository, liveViewerOutboxRepository);

  @Test
  void 방송_중인_라이브에_입장하면_세션과_시청자_수를_돌려준다() {
    UUID sessionId = UUID.randomUUID();
    givenViewableAndOutboxSaved(LiveStatus.RUNNING);
    when(viewerSessionRepository.registerOrGet(eq(LIVE_ID), eq(DEVICE_ID), any()))
        .thenReturn(sessionId);
    when(viewerSessionRepository.countViewers(LIVE_ID)).thenReturn(3L);

    ViewerEnterResult result = service.enter(LIVE_ID, USER_ID, DEVICE_ID);

    assertThat(result).isEqualTo(new ViewerEnterResult(sessionId, 3L));
  }

  @Test
  void 입장하면_PENDING으로_먼저_저장하고_세션이_정해지면_READY로_바꾼다() {
    UUID sessionId = UUID.randomUUID();
    List<OutboxStatus> savedStatuses = new ArrayList<>();
    givenViewableAndOutboxSaved(LiveStatus.RUNNING, savedStatuses);
    when(viewerSessionRepository.registerOrGet(eq(LIVE_ID), eq(DEVICE_ID), any()))
        .thenReturn(sessionId);

    service.enter(LIVE_ID, USER_ID, DEVICE_ID);

    assertThat(savedStatuses).containsExactly(OutboxStatus.PENDING, OutboxStatus.READY);
  }

  @Test
  void 입장할_때마다_누적_입장자에_더한다() {
    givenViewableAndOutboxSaved(LiveStatus.RUNNING);
    when(viewerSessionRepository.registerOrGet(eq(LIVE_ID), eq(DEVICE_ID), any()))
        .thenReturn(UUID.randomUUID());

    service.enter(LIVE_ID, USER_ID, DEVICE_ID);

    verify(viewerSessionRepository).addVisitor(LIVE_ID, USER_ID);
  }

  @Test
  void 같은_기기가_다시_입장해도_기존_세션으로_READY_행을_남긴다() {
    UUID existingSessionId = UUID.randomUUID();
    List<OutboxStatus> savedStatuses = new ArrayList<>();
    givenViewableAndOutboxSaved(LiveStatus.PAUSED, savedStatuses);
    when(viewerSessionRepository.registerOrGet(eq(LIVE_ID), eq(DEVICE_ID), any()))
        .thenReturn(existingSessionId);
    when(viewerSessionRepository.countViewers(LIVE_ID)).thenReturn(1L);

    ViewerEnterResult result = service.enter(LIVE_ID, USER_ID, DEVICE_ID);

    assertThat(result.sessionId()).isEqualTo(existingSessionId);
    assertThat(result.viewerCount()).isEqualTo(1L);
    assertThat(savedStatuses).containsExactly(OutboxStatus.PENDING, OutboxStatus.READY);
  }

  @Test
  void 로그인하지_않으면_401이고_기록과_세션을_만들지_않는다() {
    assertThatThrownBy(() -> service.enter(LIVE_ID, null, DEVICE_ID))
        .isInstanceOf(BusinessException.class);

    verify(liveViewerOutboxRepository, never()).save(any());
    verify(viewerSessionRepository, never()).registerOrGet(any(), any(), any());
  }

  @Test
  void 방송_중이_아니면_409이고_기록과_세션을_만들지_않는다() {
    when(liveQueryService.getStatus(LIVE_ID)).thenReturn(LiveStatus.READY);

    assertThatThrownBy(() -> service.enter(LIVE_ID, USER_ID, DEVICE_ID))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION.message());

    verify(liveViewerOutboxRepository, never()).save(any());
    verify(viewerSessionRepository, never()).registerOrGet(any(), any(), any());
  }

  @Test
  void 로그인_검사는_방송_상태_검사보다_먼저_한다() {
    assertThatThrownBy(() -> service.enter(LIVE_ID, null, DEVICE_ID))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining(CommonErrorCode.UNAUTHORIZED.message());

    verify(liveQueryService, never()).getStatus(any());
  }

  private void givenViewableAndOutboxSaved(LiveStatus status) {
    givenViewableAndOutboxSaved(status, new ArrayList<>());
  }

  private void givenViewableAndOutboxSaved(LiveStatus status, List<OutboxStatus> savedStatuses) {
    when(liveQueryService.getStatus(LIVE_ID)).thenReturn(status);
    when(liveViewerOutboxRepository.save(any())).thenAnswer(invocation -> {
      LiveViewerOutbox outbox = invocation.getArgument(0);
      savedStatuses.add(outbox.getStatus());
      return outbox;
    });
  }
}
