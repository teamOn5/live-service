package com.teamon5.livepick.media.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.domain.enums.MediaType;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MediaQueryServiceImplTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  private final MediaRepository repository = mock(MediaRepository.class);
  private final MediaQueryService service = new MediaQueryServiceImpl(repository);

  @Test
  void 미디어_UUID를_내부_ID로_바꾼다() {
    UUID uuid = UUID.randomUUID();
    when(repository.findAllByMediaUuids(Set.of(uuid))).thenReturn(List.of(media(3L, uuid)));

    assertThat(service.getMediaIds(List.of(uuid, uuid))).isEqualTo(Map.of(uuid, 3L));
  }

  @Test
  void 없는_미디어가_있으면_404() {
    UUID found = UUID.randomUUID();
    UUID missing = UUID.randomUUID();
    when(repository.findAllByMediaUuids(Set.of(found, missing)))
        .thenReturn(List.of(media(3L, found)));

    assertThatThrownBy(() -> service.getMediaIds(List.of(found, missing)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.MEDIA_NOT_FOUND);
  }

  private Media media(Long id, UUID uuid) {
    return Media.restore(id, uuid, MediaType.IMAGE, "path", "name", "file.png", "image/png",
        100L, NOW, NOW);
  }
}
