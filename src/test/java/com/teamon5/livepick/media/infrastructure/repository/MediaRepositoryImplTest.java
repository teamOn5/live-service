package com.teamon5.livepick.media.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.teamon5.livepick.media.domain.enums.MediaPurpose;
import com.teamon5.livepick.media.domain.enums.MediaStatus;
import com.teamon5.livepick.media.domain.enums.MediaType;
import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import com.teamon5.livepick.media.infrastructure.mysql.entity.MediaEntity;
import com.teamon5.livepick.media.infrastructure.mysql.repository.MediaJpaRepository;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class MediaRepositoryImplTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  private final MediaJpaRepository mediaJpaRepository = mock(MediaJpaRepository.class);
  private final MediaRepository repository = new MediaRepositoryImpl(mediaJpaRepository);

  @Test
  void 저장하면_내부_ID가_채워진_도메인_모델을_반환한다() {
    Media media = Media.create(MediaType.IMAGE, null, "thumb.png", "thumb.png", "image/png",
        100L, NOW);
    when(mediaJpaRepository.save(any(MediaEntity.class))).thenReturn(
        new MediaEntity(7L, media.getMediaUuid(), MediaType.IMAGE, MediaPurpose.LIVE_THUMBNAIL,
            MediaStatus.COMPLETED, null, "thumb.png", "thumb.png", "image/png", 100L, null, null,
            null, NOW, NOW));

    Media saved = repository.save(media);

    assertThat(saved.getId()).isEqualTo(7L);
    assertThat(saved.getMediaUuid()).isEqualTo(media.getMediaUuid());
  }
}
