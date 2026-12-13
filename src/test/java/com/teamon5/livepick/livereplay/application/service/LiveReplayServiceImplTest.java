package com.teamon5.livepick.livereplay.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.livereplay.application.dto.LiveReplayResult;
import com.teamon5.livepick.livereplay.domain.enums.ReplayStatus;
import com.teamon5.livepick.livereplay.domain.model.LiveReplay;
import com.teamon5.livepick.livereplay.domain.model.RecordingSegment;
import com.teamon5.livepick.livereplay.domain.repository.LiveReplayRepository;
import com.teamon5.livepick.livereplay.domain.repository.RecordingSegmentRepository;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveReplayServiceImplTest {

  private final LiveStreamService liveStreamService = mock(LiveStreamService.class);
  private final LiveReplayRepository liveReplayRepository = mock(LiveReplayRepository.class);
  private final RecordingSegmentRepository recordingSegmentRepository =
      mock(RecordingSegmentRepository.class);
  private final LiveReplayServiceImpl service = new LiveReplayServiceImpl(liveStreamService,
      liveReplayRepository, recordingSegmentRepository);

  @Test
  void 녹화_파일을_기록하고_다시보기를_PROCESSING으로_응답한다() {
    UUID liveUuid = UUID.randomUUID();
    when(liveStreamService.findLiveUuidByStreamKey("token", "sk_abc")).thenReturn(liveUuid);
    when(liveReplayRepository.findByLiveUuid(liveUuid))
        .thenReturn(Optional.of(LiveReplay.create(liveUuid, LocalDateTime.now())));

    LiveReplayResult result = service.acceptRecording("token", "sk_abc", "/var/rec/sk_abc-1.flv");

    assertThat(result.liveUuid()).isEqualTo(liveUuid);
    assertThat(result.replayStatus()).isEqualTo(ReplayStatus.PROCESSING);
    verify(recordingSegmentRepository).saveIfAbsent(any(RecordingSegment.class));
    verify(liveReplayRepository).saveIfAbsent(any(LiveReplay.class));
  }

  @Test
  void 이미_있는_다시보기면_기존_상태를_응답한다() {
    UUID liveUuid = UUID.randomUUID();
    when(liveStreamService.findLiveUuidByStreamKey("token", "sk_abc")).thenReturn(liveUuid);
    LiveReplay existing = LiveReplay.restore(1L, liveUuid, 10L, ReplayStatus.READY, 0, 3900,
        LocalDateTime.now(), LocalDateTime.now());
    when(liveReplayRepository.findByLiveUuid(liveUuid)).thenReturn(Optional.of(existing));

    LiveReplayResult result = service.acceptRecording("token", "sk_abc", "/var/rec/sk_abc-2.flv");

    assertThat(result.replayStatus()).isEqualTo(ReplayStatus.READY);
  }

  @Test
  void 다시보기를_찾을_수_없으면_500() {
    UUID liveUuid = UUID.randomUUID();
    when(liveStreamService.findLiveUuidByStreamKey("token", "sk_abc")).thenReturn(liveUuid);
    when(liveReplayRepository.findByLiveUuid(liveUuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.acceptRecording("token", "sk_abc", "/var/rec/sk_abc-3.flv"))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(CommonErrorCode.INTERNAL_SERVER_ERROR);
  }
}
