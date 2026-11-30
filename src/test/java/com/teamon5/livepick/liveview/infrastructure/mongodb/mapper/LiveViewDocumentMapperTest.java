package com.teamon5.livepick.liveview.infrastructure.mongodb.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.liveview.domain.enums.AccessAction;
import com.teamon5.livepick.liveview.domain.model.LiveAccessLog;
import com.teamon5.livepick.liveview.domain.model.UserLiveState;
import com.teamon5.livepick.liveview.infrastructure.mongodb.document.LiveAccessLogDocument;
import com.teamon5.livepick.liveview.infrastructure.mongodb.document.UserLiveStateDocument;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveViewDocumentMapperTest {

  private static final Instant NOW = Instant.parse("2026-12-01T11:11:50Z");

  @Test
  void 사용자_상태를_Document로_변환하고_복원하면_같은_값이다() {
    UserLiveState state = new UserLiveState(UUID.randomUUID(), NOW);

    UserLiveStateDocument document = LiveViewDocumentMapper.toDocument(state);

    assertThat(document.userUuid()).isEqualTo(state.userUuid());
    assertThat(document.updatedAt()).isEqualTo(NOW);
    assertThat(LiveViewDocumentMapper.toDomain(document)).isEqualTo(state);
  }

  @Test
  void 접근_로그는_이벤트_id를_Document_식별자로_쓴다() {
    LiveAccessLog log = new LiveAccessLog("evt-enter-0001", UUID.randomUUID(),
        UUID.randomUUID(), "ios-9f8e", UUID.randomUUID(), AccessAction.ENTER, null, NOW,
        NOW.plusSeconds(1));

    LiveAccessLogDocument document = LiveViewDocumentMapper.toDocument(log);

    assertThat(document.eventId()).isEqualTo("evt-enter-0001");
    assertThat(document.action()).isEqualTo(AccessAction.ENTER);
    assertThat(document.occurredAt()).isEqualTo(NOW);
    assertThat(LiveViewDocumentMapper.toDomain(document)).isEqualTo(log);
  }
}
