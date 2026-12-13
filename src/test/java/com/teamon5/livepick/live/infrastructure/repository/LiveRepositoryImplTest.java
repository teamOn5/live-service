package com.teamon5.livepick.live.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveEntity;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveHashtagEntity;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveHostEntity;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveHashtagJpaRepository;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveHostJpaRepository;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveJpaRepository;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveNoticeJpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LiveRepositoryImplTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final LocalDateTime NOW = LocalDateTime.of(2099, 12, 1, 9, 0);

  private final LiveJpaRepository liveJpaRepository = mock(LiveJpaRepository.class);
  private final LiveHashtagJpaRepository liveHashtagJpaRepository =
      mock(LiveHashtagJpaRepository.class);
  private final LiveHostJpaRepository liveHostJpaRepository = mock(LiveHostJpaRepository.class);
  private final LiveRepository repository = new LiveRepositoryImpl(liveJpaRepository,
      liveHashtagJpaRepository, liveHostJpaRepository, mock(LiveNoticeJpaRepository.class));

  @Test
  @SuppressWarnings("unchecked")
  void 저장하면_방송과_해시태그와_호스트를_같은_방송_UUID로_저장한다() {
    Live live = Live.create(SHOP_ID, UUID.randomUUID(), LiveCategory.FASHION, 1L, "겨울 니트",
        null, NOW.plusHours(1), NOW.plusHours(2), NOW);
    live.addHashtag("니트");
    live.addHost("유진", null, 0);

    repository.save(live);

    ArgumentCaptor<LiveEntity> liveCaptor = ArgumentCaptor.forClass(LiveEntity.class);
    ArgumentCaptor<List<LiveHashtagEntity>> hashtagCaptor = ArgumentCaptor.forClass(List.class);
    ArgumentCaptor<List<LiveHostEntity>> hostCaptor = ArgumentCaptor.forClass(List.class);
    verify(liveJpaRepository).save(liveCaptor.capture());
    verify(liveHashtagJpaRepository).saveAll(hashtagCaptor.capture());
    verify(liveHostJpaRepository).saveAll(hostCaptor.capture());
    assertThat(liveCaptor.getValue().getLiveUuid()).isEqualTo(live.getLiveUuid());
    assertThat(hashtagCaptor.getValue()).extracting(LiveHashtagEntity::getLiveUuid)
        .containsExactly(live.getLiveUuid());
    assertThat(hostCaptor.getValue()).extracting(LiveHostEntity::getLiveUuid)
        .containsExactly(live.getLiveUuid());
  }

  @Test
  void 예정_라이브_개수는_삭제되지_않은_방송만_센다() {
    List<LiveStatus> waiting = List.of(LiveStatus.CREATED, LiveStatus.READY);
    when(liveJpaRepository.countByShopIdAndStatusInAndDeletedAtIsNull(SHOP_ID, waiting))
        .thenReturn(2L);

    assertThat(repository.countByShopIdAndStatusIn(SHOP_ID, waiting)).isEqualTo(2L);
  }
}
