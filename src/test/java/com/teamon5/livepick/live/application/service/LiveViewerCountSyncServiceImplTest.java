package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import com.teamon5.livepick.liveview.application.dto.ViewerCountResult;
import com.teamon5.livepick.liveview.application.service.LiveViewerSessionService;
import com.teamon5.livepick.livestream.application.client.LiveRealtimePublisher;
import com.teamon5.livepick.livestream.application.dto.LiveViewerCountBroadcast;
import com.teamon5.livepick.livestream.domain.enums.LiveRealtimeAudience;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LiveViewerCountSyncServiceImplTest {

  private final LiveViewerSessionService liveViewerSessionService =
      mock(LiveViewerSessionService.class);
  private final LiveReadRepository liveReadRepository = mock(LiveReadRepository.class);
  private final LiveRealtimePublisher liveRealtimePublisher = mock(LiveRealtimePublisher.class);
  private final LiveViewerCountSyncService service = new LiveViewerCountSyncServiceImpl(
      liveViewerSessionService, liveReadRepository, liveRealtimePublisher);

  @Test
  void 읽기_모델_동기화는_활성_라이브의_접속자_수를_저장하고_발행하지_않는다() {
    UUID liveUuid = UUID.randomUUID();
    when(liveViewerSessionService.findActiveLiveUuids()).thenReturn(List.of(liveUuid));
    when(liveViewerSessionService.countViewers(liveUuid)).thenReturn(new ViewerCountResult(7, 9));
    when(liveReadRepository.findById(liveUuid)).thenReturn(Optional.of(live(liveUuid, 0L)));

    service.syncReadModel();

    ArgumentCaptor<LiveReadModel> saved = ArgumentCaptor.forClass(LiveReadModel.class);
    verify(liveReadRepository).save(saved.capture());
    assertThat(saved.getValue().viewerCount()).isEqualTo(7L);
    verifyNoInteractions(liveRealtimePublisher);
  }

  @Test
  void 읽기_모델_동기화는_접속자가_모두_나간_라이브에_다음_주기에_0을_한_번_반영한다() {
    UUID liveUuid = UUID.randomUUID();
    when(liveViewerSessionService.findActiveLiveUuids()).thenReturn(List.of(liveUuid), List.of());
    when(liveViewerSessionService.countViewers(liveUuid)).thenReturn(new ViewerCountResult(3, 3));
    when(liveReadRepository.findById(liveUuid))
        .thenReturn(Optional.of(live(liveUuid, 0L)), Optional.of(live(liveUuid, 3L)));

    service.syncReadModel();
    service.syncReadModel();

    ArgumentCaptor<LiveReadModel> saved = ArgumentCaptor.forClass(LiveReadModel.class);
    verify(liveReadRepository, times(2)).save(saved.capture());
    assertThat(saved.getAllValues()).extracting(LiveReadModel::viewerCount)
        .containsExactly(3L, 0L);
  }

  @Test
  void 읽기_모델의_접속자_수가_같으면_저장하지_않는다() {
    UUID liveUuid = UUID.randomUUID();
    when(liveViewerSessionService.findActiveLiveUuids()).thenReturn(List.of(liveUuid));
    when(liveViewerSessionService.countViewers(liveUuid)).thenReturn(new ViewerCountResult(5, 5));
    when(liveReadRepository.findById(liveUuid)).thenReturn(Optional.of(live(liveUuid, 5L)));

    service.syncReadModel();

    verify(liveReadRepository, never()).save(any());
  }

  @Test
  void 접속자_수가_안_바뀌어도_호출할_때마다_시청자와_판매자에게_발행한다() {
    UUID liveUuid = UUID.randomUUID();
    when(liveViewerSessionService.findActiveLiveUuids()).thenReturn(List.of(liveUuid));
    when(liveViewerSessionService.countViewers(liveUuid)).thenReturn(new ViewerCountResult(4, 4));

    service.broadcast();
    service.broadcast();

    verify(liveRealtimePublisher, times(2)).publish(eq(liveUuid),
        eq(LiveRealtimeAudience.VIEWERS), eq("VIEWER_COUNT"),
        eq(new LiveViewerCountBroadcast(4)));
    verify(liveRealtimePublisher, times(2)).publish(eq(liveUuid),
        eq(LiveRealtimeAudience.SELLER), eq("VIEWER_COUNT"),
        eq(new LiveViewerCountBroadcast(4)));
    verifyNoInteractions(liveReadRepository);
  }

  @Test
  void 접속자가_모두_나간_라이브는_다음_발행에서_0을_한_번_보낸다() {
    UUID liveUuid = UUID.randomUUID();
    when(liveViewerSessionService.findActiveLiveUuids()).thenReturn(List.of(liveUuid), List.of());
    when(liveViewerSessionService.countViewers(liveUuid)).thenReturn(new ViewerCountResult(2, 2));

    service.broadcast();
    service.broadcast();

    verify(liveRealtimePublisher).publish(eq(liveUuid), eq(LiveRealtimeAudience.VIEWERS),
        eq("VIEWER_COUNT"), eq(new LiveViewerCountBroadcast(0)));
  }

  private LiveReadModel live(UUID liveUuid, long viewerCount) {
    Instant now = Instant.parse("2026-12-01T11:00:00Z");
    return new LiveReadModel(liveUuid, LiveStatus.RUNNING, null, null, "겨울 니트", null, null,
        LiveCategory.FASHION, List.of(), now, now.plusSeconds(3600), now.plusSeconds(600), now,
        null, null, null, List.of(), List.of(), List.of(), false, true, null, null, null, null,
        null, viewerCount, 0L, false, 1L, null, now, now);
  }
}
