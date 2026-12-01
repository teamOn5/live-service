package com.teamon5.livepick.live.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import com.teamon5.livepick.live.infrastructure.mongodb.mapper.LiveReadDocumentMapper;
import com.teamon5.livepick.live.infrastructure.mongodb.repository.LiveReadQueryRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveReadRepositoryImplTest {

  private final LiveReadQueryRepository liveReadQueryRepository =
      mock(LiveReadQueryRepository.class);
  private final LiveReadRepository repository =
      new LiveReadRepositoryImpl(liveReadQueryRepository);

  @Test
  void 문서를_찾으면_도메인_모델로_바꿔_반환한다() {
    LiveReadModel live = live();
    when(liveReadQueryRepository.findById(live.liveUuid()))
        .thenReturn(Optional.of(LiveReadDocumentMapper.toDocument(live)));

    assertThat(repository.findById(live.liveUuid())).contains(live);
  }

  @Test
  void 문서가_없으면_빈_값을_반환한다() {
    UUID liveUuid = UUID.randomUUID();
    when(liveReadQueryRepository.findById(liveUuid)).thenReturn(Optional.empty());

    assertThat(repository.findById(liveUuid)).isEmpty();
  }

  private LiveReadModel live() {
    Instant now = Instant.parse("2026-12-01T11:00:00Z");
    return new LiveReadModel(UUID.randomUUID(), LiveStatus.RUNNING, null, null, "겨울 니트", null,
        null, null, List.of(), now, now.plusSeconds(3600), now.plusSeconds(600), null, null, null,
        null, List.of(), List.of(), List.of(), false, true, null, null, null, null, null, 15L, 0L,
        false, 0L, null, now, now);
  }
}
