package com.teamon5.livepick.media.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import com.teamon5.livepick.media.domain.enums.MediaType;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class MediaCommandServiceImplTest {

  private final MediaRepository repository = mock(MediaRepository.class);
  private final MediaCommandService service = new MediaCommandServiceImpl(repository);

  @Test
  void 이미지마다_미디어를_저장하고_요청_순서대로_내부_ID를_반환한다() {
    AtomicLong ids = new AtomicLong(10);
    when(repository.save(any())).thenAnswer(invocation -> {
      Media media = invocation.getArgument(0);
      return Media.restore(ids.incrementAndGet(), media.getMediaUuid(), media.getMediaType(),
          media.getFullPath(), media.getName(), media.getFileName(), media.getFileType(),
          media.getFileSize(), media.getCreatedAt(), media.getUpdatedAt());
    });

    List<Long> result = service.createImages(List.of(image("thumb.png", 100L),
        image("host.jpg", 200L)));

    assertThat(result).containsExactly(11L, 12L);
    ArgumentCaptor<Media> captor = ArgumentCaptor.forClass(Media.class);
    verify(repository, times(2)).save(captor.capture());
    assertThat(captor.getAllValues()).extracting(Media::getMediaType)
        .containsOnly(MediaType.IMAGE);
    assertThat(captor.getAllValues()).extracting(Media::getFileName)
        .containsExactly("thumb.png", "host.jpg");
  }

  @Test
  void 이미지가_10MB를_넘으면_400() {
    assertThatThrownBy(() -> service.createImages(List.of(image("big.png",
        10L * 1024 * 1024 + 1))))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.INVALID_MEDIA_FILE_SIZE);
  }

  private ImageUpload image(String fileName, Long size) {
    return new ImageUpload(fileName, "image/png", size,
        () -> new ByteArrayInputStream(new byte[0]));
  }
}
