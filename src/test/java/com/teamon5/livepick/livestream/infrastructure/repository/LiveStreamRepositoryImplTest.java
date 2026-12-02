package com.teamon5.livepick.livestream.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.teamon5.livepick.livestream.domain.model.LiveStream;
import com.teamon5.livepick.livestream.domain.repository.LiveStreamRepository;
import com.teamon5.livepick.livestream.infrastructure.mysql.entity.LiveStreamEntity;
import com.teamon5.livepick.livestream.infrastructure.mysql.repository.LiveStreamJpaRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LiveStreamRepositoryImplTest {

  private final LiveStreamJpaRepository liveStreamJpaRepository =
      mock(LiveStreamJpaRepository.class);
  private final LiveStreamRepository repository =
      new LiveStreamRepositoryImpl(liveStreamJpaRepository);

  @Test
  void 도메인_모델을_엔티티로_바꿔_저장한다() {
    LiveStream stream = LiveStream.create(UUID.randomUUID(), "sk_abc", "rtmps://ingest/live",
        null, null);

    repository.save(stream);

    ArgumentCaptor<LiveStreamEntity> captor = ArgumentCaptor.forClass(LiveStreamEntity.class);
    verify(liveStreamJpaRepository).save(captor.capture());
    assertThat(captor.getValue().getLiveUuid()).isEqualTo(stream.getLiveUuid());
    assertThat(captor.getValue().getStreamKey()).isEqualTo("sk_abc");
  }
}
