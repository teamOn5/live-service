package com.teamon5.livepick.livestream.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.teamon5.livepick.livestream.application.dto.LiveStreamResult;
import com.teamon5.livepick.livestream.domain.model.LiveStream;
import com.teamon5.livepick.livestream.domain.repository.LiveStreamRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LiveStreamServiceImplTest {

  private final LiveStreamRepository repository = mock(LiveStreamRepository.class);
  private final LiveStreamService service = new LiveStreamServiceImpl(repository,
      new LiveStreamProperties("rtmps://ingest/live"));

  @Test
  void 송출_키를_발급하고_설정된_송출_주소와_함께_저장한다() {
    UUID liveUuid = UUID.randomUUID();

    LiveStreamResult result = service.create(liveUuid);

    assertThat(result.streamKey()).startsWith("sk_").hasSize(35);
    assertThat(result.ingestUrl()).isEqualTo("rtmps://ingest/live");
    ArgumentCaptor<LiveStream> captor = ArgumentCaptor.forClass(LiveStream.class);
    verify(repository).save(captor.capture());
    assertThat(captor.getValue().getLiveUuid()).isEqualTo(liveUuid);
    assertThat(captor.getValue().getStreamKey()).isEqualTo(result.streamKey());
  }

  @Test
  void 방송마다_다른_송출_키를_발급한다() {
    assertThat(service.create(UUID.randomUUID()).streamKey())
        .isNotEqualTo(service.create(UUID.randomUUID()).streamKey());
  }
}
