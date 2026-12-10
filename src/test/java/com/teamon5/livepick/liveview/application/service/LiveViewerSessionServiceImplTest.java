package com.teamon5.livepick.liveview.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.event.live.LiveEventType;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.liveview.application.dto.ViewerCountResult;
import com.teamon5.livepick.liveview.application.dto.ViewerEnterResult;
import com.teamon5.livepick.liveview.domain.enums.LiveLeftReason;
import com.teamon5.livepick.liveview.domain.enums.OutboxStatus;
import com.teamon5.livepick.liveview.domain.model.LiveViewerOutbox;
import com.teamon5.livepick.liveview.domain.model.StaleViewer;
import com.teamon5.livepick.liveview.domain.repository.LiveViewerOutboxRepository;
import com.teamon5.livepick.liveview.domain.repository.ViewerSessionRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
    givenViewableAndOutboxSaved(LiveStatus.RUNNING, new ArrayList<>());
    when(viewerSessionRepository.registerOrGet(eq(LIVE_ID), eq(USER_ID), eq(DEVICE_ID), any()))
        .thenReturn(sessionId);
    when(viewerSessionRepository.countViewers(LIVE_ID)).thenReturn(3L);

    ViewerEnterResult result = service.enter(LIVE_ID, USER_ID, DEVICE_ID);

    assertThat(result).isEqualTo(new ViewerEnterResult(sessionId, 3L));
  }

  @Test
  void 입장하면_PENDING으로_먼저_저장하고_세션이_정해지면_READY로_바꾼다() {
    List<OutboxStatus> savedStatuses = new ArrayList<>();
    givenViewableAndOutboxSaved(LiveStatus.RUNNING, savedStatuses);
    when(viewerSessionRepository.registerOrGet(eq(LIVE_ID), eq(USER_ID), eq(DEVICE_ID), any()))
        .thenReturn(UUID.randomUUID());

    service.enter(LIVE_ID, USER_ID, DEVICE_ID);

    assertThat(savedStatuses).containsExactly(OutboxStatus.PENDING, OutboxStatus.READY);
  }

  @Test
  void 입장할_때마다_누적_입장자에_더한다() {
    givenViewableAndOutboxSaved(LiveStatus.RUNNING, new ArrayList<>());
    when(viewerSessionRepository.registerOrGet(eq(LIVE_ID), eq(USER_ID), eq(DEVICE_ID), any()))
        .thenReturn(UUID.randomUUID());

    service.enter(LIVE_ID, USER_ID, DEVICE_ID);

    verify(viewerSessionRepository).addVisitor(LIVE_ID, USER_ID);
  }

  @Test
  void 같은_기기가_다른_라이브에_들어오면_이전_라이브에서_SWITCHED_LIVE로_퇴장시킨다() {
    UUID previousLiveId = UUID.randomUUID();
    UUID sessionId = UUID.randomUUID();
    List<LiveViewerOutbox> saved = new ArrayList<>();
    givenViewableAndOutboxSaved(LiveStatus.RUNNING, new ArrayList<>(), saved);
    when(viewerSessionRepository.switchCurrentLive(USER_ID, DEVICE_ID, LIVE_ID))
        .thenReturn(Optional.of(previousLiveId));
    when(viewerSessionRepository.removeViewer(previousLiveId, USER_ID, DEVICE_ID))
        .thenReturn(Optional.of(sessionId));
    when(viewerSessionRepository.registerOrGet(eq(LIVE_ID), eq(USER_ID), eq(DEVICE_ID), any()))
        .thenReturn(UUID.randomUUID());

    service.enter(LIVE_ID, USER_ID, DEVICE_ID);

    LiveViewerOutbox switched = saved.stream()
        .filter(outbox -> LiveEventType.LEFT.equals(outbox.getEventType()))
        .findFirst()
        .orElseThrow();
    assertThat(switched.getLiveUuid()).isEqualTo(previousLiveId);
    assertThat(switched.getLeaveReason()).isEqualTo(LiveLeftReason.SWITCHED_LIVE);
    assertThat(switched.getStatus()).isEqualTo(OutboxStatus.READY);
  }

  @Test
  void 같은_라이브에_다시_들어와도_퇴장시키지_않는다() {
    givenViewableAndOutboxSaved(LiveStatus.RUNNING, new ArrayList<>());
    when(viewerSessionRepository.switchCurrentLive(USER_ID, DEVICE_ID, LIVE_ID))
        .thenReturn(Optional.of(LIVE_ID));
    when(viewerSessionRepository.registerOrGet(eq(LIVE_ID), eq(USER_ID), eq(DEVICE_ID), any()))
        .thenReturn(UUID.randomUUID());

    service.enter(LIVE_ID, USER_ID, DEVICE_ID);

    verify(viewerSessionRepository, never()).removeViewer(any(), any(), any());
  }

  @Test
  void 로그인하지_않으면_401이고_기록과_세션을_만들지_않는다() {
    assertThatThrownBy(() -> service.enter(LIVE_ID, null, DEVICE_ID))
        .isInstanceOf(BusinessException.class);

    verify(liveViewerOutboxRepository, never()).save(any());
    verify(viewerSessionRepository, never()).registerOrGet(any(), any(), any(), any());
  }

  @Test
  void 방송_중이_아니면_409이고_기록과_세션을_만들지_않는다() {
    when(liveQueryService.getStatus(LIVE_ID)).thenReturn(LiveStatus.READY);

    assertThatThrownBy(() -> service.enter(LIVE_ID, USER_ID, DEVICE_ID))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION.message());

    verify(liveViewerOutboxRepository, never()).save(any());
    verify(viewerSessionRepository, never()).registerOrGet(any(), any(), any(), any());
  }

  @Test
  void 하트비트는_세션이_있으면_갱신하고_현재_시청자_수를_돌려준다() {
    when(liveQueryService.getStatus(LIVE_ID)).thenReturn(LiveStatus.RUNNING);
    when(viewerSessionRepository.refreshHeartbeat(eq(LIVE_ID), eq(USER_ID), eq(DEVICE_ID),
        anyLong())).thenReturn(true);
    when(viewerSessionRepository.countViewers(LIVE_ID)).thenReturn(7L);

    assertThat(service.heartbeat(LIVE_ID, USER_ID, DEVICE_ID)).isEqualTo(7L);
  }

  @Test
  void 세션이_없는_하트비트는_409이다() {
    when(liveQueryService.getStatus(LIVE_ID)).thenReturn(LiveStatus.RUNNING);
    when(viewerSessionRepository.refreshHeartbeat(eq(LIVE_ID), eq(USER_ID), eq(DEVICE_ID),
        anyLong())).thenReturn(false);

    assertThatThrownBy(() -> service.heartbeat(LIVE_ID, USER_ID, DEVICE_ID))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION.message());
  }

  @Test
  void 방송이_끝난_뒤의_하트비트는_갱신하지_않는다() {
    when(liveQueryService.getStatus(LIVE_ID)).thenReturn(LiveStatus.TERMINATED);

    assertThatThrownBy(() -> service.heartbeat(LIVE_ID, USER_ID, DEVICE_ID))
        .isInstanceOf(BusinessException.class);

    verify(viewerSessionRepository, never()).refreshHeartbeat(any(), any(), any(), anyLong());
  }

  @Test
  void 로그인하지_않은_하트비트는_401이다() {
    assertThatThrownBy(() -> service.heartbeat(LIVE_ID, null, DEVICE_ID))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining(CommonErrorCode.UNAUTHORIZED.message());
  }

  @Test
  void 퇴장하면_지운_세션으로_사용자_퇴장_행을_READY로_남긴다() {
    UUID sessionId = UUID.randomUUID();
    List<LiveViewerOutbox> saved = new ArrayList<>();
    givenLeaveOutboxSaved(new ArrayList<>(), saved);
    when(viewerSessionRepository.removeViewer(LIVE_ID, USER_ID, DEVICE_ID))
        .thenReturn(Optional.of(sessionId));

    service.leave(LIVE_ID, USER_ID, DEVICE_ID);

    assertThat(saved.get(saved.size() - 1).getSessionId()).isEqualTo(sessionId);
    assertThat(saved.get(saved.size() - 1).getLeaveReason())
        .isEqualTo(LiveLeftReason.USER_EXIT);
  }

  @Test
  void 이미_퇴장한_기기면_행을_SKIPPED로_남기고_예외_없이_끝난다() {
    List<OutboxStatus> savedStatuses = new ArrayList<>();
    givenLeaveOutboxSaved(savedStatuses, new ArrayList<>());
    when(viewerSessionRepository.removeViewer(LIVE_ID, USER_ID, DEVICE_ID))
        .thenReturn(Optional.empty());

    service.leave(LIVE_ID, USER_ID, DEVICE_ID);

    assertThat(savedStatuses).containsExactly(OutboxStatus.PENDING, OutboxStatus.SKIPPED);
  }

  @Test
  void 로그인하지_않으면_퇴장은_401이고_아무것도_지우지_않는다() {
    assertThatThrownBy(() -> service.leave(LIVE_ID, null, DEVICE_ID))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining(CommonErrorCode.UNAUTHORIZED.message());

    verify(viewerSessionRepository, never()).removeViewer(any(), any(), any());
    verify(liveViewerOutboxRepository, never()).save(any());
  }

  @Test
  void 하트비트가_끊긴_시청자는_마지막_하트비트_시각으로_자동_퇴장_READY_행을_남긴다() {
    UUID sessionId = UUID.randomUUID();
    List<LiveViewerOutbox> saved = new ArrayList<>();
    givenLeaveOutboxSaved(new ArrayList<>(), saved);
    when(viewerSessionRepository.findActiveLiveUuids()).thenReturn(List.of(LIVE_ID));
    when(viewerSessionRepository.findStaleViewers(LIVE_ID, 40_000L))
        .thenReturn(List.of(new StaleViewer(USER_ID, DEVICE_ID, 30_000L)));
    when(viewerSessionRepository.removeIfStale(LIVE_ID, USER_ID, DEVICE_ID, 40_000L))
        .thenReturn(Optional.of(sessionId));

    service.expireStaleViewers(100_000L);

    LiveViewerOutbox expired = saved.get(saved.size() - 1);
    assertThat(expired.getLeaveReason()).isEqualTo(LiveLeftReason.HEARTBEAT_TIMEOUT);
    assertThat(expired.getOccurredAt()).isEqualTo(Instant.ofEpochMilli(30_000L));
    assertThat(expired.getSessionId()).isEqualTo(sessionId);
    assertThat(expired.getStatus()).isEqualTo(OutboxStatus.READY);
    verify(viewerSessionRepository).deactivateIfEmpty(LIVE_ID);
  }

  @Test
  void 자동_퇴장_중_하트비트가_들어와_지우지_못했으면_SKIPPED로_남긴다() {
    List<OutboxStatus> savedStatuses = new ArrayList<>();
    givenLeaveOutboxSaved(savedStatuses, new ArrayList<>());
    when(viewerSessionRepository.findActiveLiveUuids()).thenReturn(List.of(LIVE_ID));
    when(viewerSessionRepository.findStaleViewers(LIVE_ID, 40_000L))
        .thenReturn(List.of(new StaleViewer(USER_ID, DEVICE_ID, 30_000L)));
    when(viewerSessionRepository.removeIfStale(LIVE_ID, USER_ID, DEVICE_ID, 40_000L))
        .thenReturn(Optional.empty());

    service.expireStaleViewers(100_000L);

    assertThat(savedStatuses).containsExactly(OutboxStatus.PENDING, OutboxStatus.SKIPPED);
  }

  @Test
  void 시청자_수_조회는_동시_접속자와_누적_입장자를_함께_돌려준다() {
    when(viewerSessionRepository.countViewers(LIVE_ID)).thenReturn(2L);
    when(viewerSessionRepository.countVisitors(LIVE_ID)).thenReturn(5L);

    ViewerCountResult result = service.countViewers(LIVE_ID);

    assertThat(result).isEqualTo(new ViewerCountResult(2L, 5L));
  }

  private void givenViewableAndOutboxSaved(LiveStatus status, List<OutboxStatus> savedStatuses) {
    givenViewableAndOutboxSaved(status, savedStatuses, new ArrayList<>());
  }

  private void givenViewableAndOutboxSaved(LiveStatus status, List<OutboxStatus> savedStatuses,
      List<LiveViewerOutbox> saved) {
    when(liveQueryService.getStatus(LIVE_ID)).thenReturn(status);
    when(liveViewerOutboxRepository.save(any())).thenAnswer(invocation -> {
      LiveViewerOutbox outbox = invocation.getArgument(0);
      savedStatuses.add(outbox.getStatus());
      saved.add(outbox);
      return outbox;
    });
  }

  private void givenLeaveOutboxSaved(List<OutboxStatus> savedStatuses,
      List<LiveViewerOutbox> saved) {
    when(liveViewerOutboxRepository.save(any())).thenAnswer(invocation -> {
      LiveViewerOutbox outbox = invocation.getArgument(0);
      savedStatuses.add(outbox.getStatus());
      saved.add(outbox);
      return outbox;
    });
  }
}
