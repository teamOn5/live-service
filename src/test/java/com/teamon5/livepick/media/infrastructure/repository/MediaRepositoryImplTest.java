package com.teamon5.livepick.media.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.teamon5.livepick.media.domain.enums.MediaType;
import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import com.teamon5.livepick.media.infrastructure.mysql.entity.MediaEntity;
import com.teamon5.livepick.media.infrastructure.mysql.repository.MediaJpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MediaRepositoryImplTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  private final MediaJpaRepository mediaJpaRepository = mock(MediaJpaRepository.class);
  private final MediaRepository repository = new MediaRepositoryImpl(mediaJpaRepository);

  @Test
  void 엔티티를_도메인_모델로_바꿔_반환한다() {
    UUID uuid = UUID.randomUUID();
    when(mediaJpaRepository.findAllByMediaUuidIn(Set.of(uuid))).thenReturn(List.of(
        new MediaEntity(3L, uuid, MediaType.IMAGE, "path", "name", "file.png", "image/png",
            100L, NOW, NOW)));

    List<Media> media = repository.findAllByMediaUuids(Set.of(uuid));

    assertThat(media).extracting(Media::getId).containsExactly(3L);
    assertThat(media).extracting(Media::getMediaUuid).containsExactly(uuid);
  }
}
