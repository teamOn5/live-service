package com.teamon5.livepick.live.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.msa.common.event.live.LiveEventType;
import com.teamon5.livepick.live.domain.enums.LiveOutboxStatus;
import com.teamon5.livepick.live.domain.model.LiveOutbox;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveOutboxTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2099, 11, 30, 19, 0);

  @Test
  void 취소_이벤트_outbox는_준비_상태로_만들어지고_이벤트_종류를_가진다() {
    UUID liveUuid = UUID.randomUUID();
    UUID shopUuid = UUID.randomUUID();

    LiveOutbox outbox = LiveOutbox.canceled(liveUuid, shopUuid, "겨울 니트",
        NOW.plusHours(1), "SELLER_CANCELED", NOW);

    assertThat(outbox.getEventId()).isNotNull();
    assertThat(outbox.getEventType()).isEqualTo(LiveEventType.CANCELED);
    assertThat(outbox.getLiveUuid()).isEqualTo(liveUuid);
    assertThat(outbox.getShopUuid()).isEqualTo(shopUuid);
    assertThat(outbox.getTitle()).isEqualTo("겨울 니트");
    assertThat(outbox.getScheduledStartAt()).isEqualTo(NOW.plusHours(1));
    assertThat(outbox.getReason()).isEqualTo("SELLER_CANCELED");
    assertThat(outbox.getOccurredAt()).isEqualTo(NOW);
    assertThat(outbox.getStatus()).isEqualTo(LiveOutboxStatus.READY);
  }
}
