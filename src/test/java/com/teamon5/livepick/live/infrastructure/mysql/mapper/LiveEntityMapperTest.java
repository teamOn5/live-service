package com.teamon5.livepick.live.infrastructure.mysql.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveEntity;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveHashtagEntity;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveHostEntity;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveNoticeEntity;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveEntityMapperTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);
  private static final UUID SELLER = UUID.randomUUID();

  @Test
  void 라이브를_엔티티로_변환하면_모든_필드가_옮겨진다() {
    Live live = createLive();
    live.start(NOW.plusHours(1));
    live.end(NOW.plusHours(2), LiveEndReason.SELLER_ENDED, SELLER);

    LiveEntity entity = LiveEntityMapper.toEntity(live);

    assertThat(entity.getLiveUuid()).isEqualTo(live.getLiveUuid());
    assertThat(entity.getShopId()).isEqualTo(live.getShopId());
    assertThat(entity.getTitle()).isEqualTo("첫 방송");
    assertThat(entity.getScheduledStartAt()).isEqualTo(live.getScheduledStartAt());
    assertThat(entity.getStatus()).isEqualTo(LiveStatus.TERMINATED);
    assertThat(entity.getEndReason()).isEqualTo(LiveEndReason.SELLER_ENDED);
    assertThat(entity.getEndedBy()).isEqualTo(SELLER);
    assertThat(entity.isChatEnabled()).isTrue();
    assertThat(entity.getVersion()).isNull();
  }

  @Test
  void 자식_엔티티는_라이브_uuid로_연결된다() {
    Live live = createLive();
    live.addHashtag("니트");
    live.addHost("유진", 3L, 1);
    live.addNotice("무료배송", SELLER, NOW);

    List<LiveHashtagEntity> hashtags = LiveEntityMapper.toHashtagEntities(live);
    List<LiveHostEntity> hosts = LiveEntityMapper.toHostEntities(live);
    List<LiveNoticeEntity> notices = LiveEntityMapper.toNoticeEntities(live);

    assertThat(hashtags).singleElement().satisfies(h -> {
      assertThat(h.getLiveUuid()).isEqualTo(live.getLiveUuid());
      assertThat(h.getTag()).isEqualTo("니트");
    });
    assertThat(hosts).singleElement().satisfies(h -> {
      assertThat(h.getLiveUuid()).isEqualTo(live.getLiveUuid());
      assertThat(h.getName()).isEqualTo("유진");
      assertThat(h.getImageMediaId()).isEqualTo(3L);
      assertThat(h.getDisplayOrder()).isEqualTo(1);
    });
    assertThat(notices).singleElement().satisfies(n -> {
      assertThat(n.getLiveUuid()).isEqualTo(live.getLiveUuid());
      assertThat(n.getContent()).isEqualTo("무료배송");
      assertThat(n.getCreatedBy()).isEqualTo(SELLER);
    });
  }

  @Test
  void 엔티티를_도메인으로_복원하면_id와_version과_자식이_유지된다() {
    LiveEntity entity = new LiveEntity(10L, UUID.randomUUID(), UUID.randomUUID(), SELLER,
        "첫 방송", "설명", 5L, LiveCategory.FASHION, NOW.plusHours(1), NOW.plusHours(2),
        LiveStatus.RUNNING, null, null, false, NOW.plusHours(1), null, null, null, null, NOW,
        NOW.plusHours(1), null, 3L);
    UUID liveUuid = entity.getLiveUuid();

    Live live = LiveEntityMapper.toDomain(entity,
        List.of(new LiveHashtagEntity(1L, liveUuid, "니트")),
        List.of(new LiveHostEntity(2L, liveUuid, "유진", null, 1)),
        List.of(new LiveNoticeEntity(3L, liveUuid, "무료배송", SELLER, NOW)));

    assertThat(live.getId()).isEqualTo(10L);
    assertThat(live.getVersion()).isEqualTo(3L);
    assertThat(live.getStatus()).isEqualTo(LiveStatus.RUNNING);
    assertThat(live.getCategory()).isEqualTo(LiveCategory.FASHION);
    assertThat(live.isChatEnabled()).isFalse();
    assertThat(live.getScheduledEndAt()).isEqualTo(NOW.plusHours(2));
    assertThat(live.getHashtags()).singleElement()
        .satisfies(h -> assertThat(h.getId()).isEqualTo(1L));
    assertThat(live.getHosts()).singleElement()
        .satisfies(h -> assertThat(h.getId()).isEqualTo(2L));
    assertThat(live.getNotices()).singleElement()
        .satisfies(n -> assertThat(n.getId()).isEqualTo(3L));
  }

  private Live createLive() {
    return Live.create(UUID.randomUUID(), SELLER, LiveCategory.FASHION, null, "첫 방송", null,
        NOW.plusHours(1), NOW.plusHours(2), NOW);
  }
}
