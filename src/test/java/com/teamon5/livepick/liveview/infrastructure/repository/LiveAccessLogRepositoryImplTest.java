package com.teamon5.livepick.liveview.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.teamon5.livepick.liveview.domain.enums.AccessAction;
import com.teamon5.livepick.liveview.domain.model.LiveAccessLog;
import com.teamon5.livepick.liveview.infrastructure.mongodb.document.LiveAccessLogDocument;
import com.teamon5.livepick.liveview.infrastructure.mongodb.repository.LiveAccessLogMongoRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

class LiveAccessLogRepositoryImplTest {

  private final LiveAccessLogMongoRepository mongoRepository =
      mock(LiveAccessLogMongoRepository.class);
  private final LiveAccessLogRepositoryImpl repository =
      new LiveAccessLogRepositoryImpl(mongoRepository);

  private LiveAccessLog log() {
    return new LiveAccessLog("event-1", UUID.randomUUID(), UUID.randomUUID(), "device-1",
        UUID.randomUUID(), AccessAction.ENTER, null, Instant.now(), Instant.now());
  }

  @Test
  void 접속_로그를_새로_기록한다() {
    repository.append(log());

    verify(mongoRepository).insert(any(LiveAccessLogDocument.class));
  }

  @Test
  void 이미_기록된_이벤트면_예외_없이_무시한다() {
    when(mongoRepository.insert(any(LiveAccessLogDocument.class)))
        .thenThrow(new DuplicateKeyException("duplicate"));

    assertThatCode(() -> repository.append(log())).doesNotThrowAnyException();
  }
}
