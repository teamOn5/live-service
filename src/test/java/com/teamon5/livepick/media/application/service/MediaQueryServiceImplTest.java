package com.teamon5.livepick.media.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.application.client.MediaStorageClient;
import com.teamon5.livepick.media.domain.enums.MediaPurpose;
import com.teamon5.livepick.media.domain.enums.MediaType;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.model.UploadTicket;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MediaQueryServiceImplTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  private final MediaRepository repository = mock(MediaRepository.class);
  private final MediaStorageClient storage = mock(MediaStorageClient.class);
  private final MediaQueryService service = new MediaQueryServiceImpl(repository, storage);

  @Test
  void 완료된_미디어의_조회_URL은_객체_키로_서명해서_반환한다() {
    Media completed = Media.create(MediaType.IMAGE, "https://s3/k.png", "thumb.png",
        "lives/thumbnails/k.png", "image/png", 100L, NOW);
    when(repository.findAllByMediaUuids(List.of(completed.getMediaUuid())))
        .thenReturn(List.of(completed));
    when(storage.presignDownload("lives/thumbnails/k.png")).thenReturn("https://signed/k.png");

    String url = service.findDownloadUrl(completed.getMediaUuid());

    assertThat(url).isEqualTo("https://signed/k.png");
  }

  @Test
  void 업로드가_완료되지_않은_미디어는_404이고_서명하지_않는다() {
    Media pending = Media.createPending(MediaPurpose.LIVE_THUMBNAIL, "thumb.png",
        "lives/thumbnails/k.png", "image/png", 100L,
        new UploadTicket(UUID.randomUUID(), UUID.randomUUID(), NOW), NOW);
    when(repository.findAllByMediaUuids(List.of(pending.getMediaUuid())))
        .thenReturn(List.of(pending));

    assertThatThrownBy(() -> service.findDownloadUrl(pending.getMediaUuid()))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.MEDIA_NOT_FOUND);
    verify(storage, never()).presignDownload(any());
  }

  @Test
  void 없는_미디어_ID이면_404() {
    UUID missing = UUID.randomUUID();
    when(repository.findAllByMediaUuids(eq(List.of(missing)))).thenReturn(List.of());

    assertThatThrownBy(() -> service.findDownloadUrl(missing))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.MEDIA_NOT_FOUND);
  }
}
