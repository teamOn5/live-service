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
import com.teamon5.livepick.media.application.dto.MediaCompleteResult;
import com.teamon5.livepick.media.application.dto.StoredObject;
import com.teamon5.livepick.media.application.dto.UploadUrlCommand;
import com.teamon5.livepick.media.application.dto.UploadUrlResult;
import com.teamon5.livepick.media.domain.enums.MediaPurpose;
import com.teamon5.livepick.media.domain.enums.MediaStatus;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.model.UploadTicket;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class MediaUploadCommandServiceImplTest {

  private static final ZoneId MEDIA_ZONE = ZoneId.of("Asia/Seoul");
  private static final String OBJECT_KEY = "lives/thumbnails/k.png";

  private final MediaRepository repository = mock(MediaRepository.class);
  private final MediaStorageClient storage = mock(MediaStorageClient.class);
  private final MediaUploadCommandService service =
      new MediaUploadCommandServiceImpl(repository, storage);

  private final UUID uploaderId = UUID.randomUUID();
  private final UUID uploadId = UUID.randomUUID();

  @Test
  void 업로드_URL을_발급하면_PENDING으로_저장하고_서명된_URL과_헤더를_반환한다() {
    when(repository.save(any(Media.class))).thenAnswer(invocation -> invocation.getArgument(0));
    when(storage.presignUpload(any(), eq("image/png"), any())).thenReturn("https://presigned");

    UploadUrlResult result = service.issueUploadUrl(uploaderId,
        new UploadUrlCommand("thumb.PNG", "image/png", 100L, MediaPurpose.LIVE_THUMBNAIL));

    ArgumentCaptor<Media> captor = ArgumentCaptor.forClass(Media.class);
    verify(repository).save(captor.capture());
    Media saved = captor.getValue();
    assertThat(saved.getStatus()).isEqualTo(MediaStatus.PENDING);
    assertThat(saved.getPurpose()).isEqualTo(MediaPurpose.LIVE_THUMBNAIL);
    assertThat(saved.getFileName()).startsWith("lives/thumbnails/").endsWith(".png");
    assertThat(saved.getTicket().isIssuedTo(uploaderId)).isTrue();
    assertThat(result.uploadId()).isEqualTo(saved.getTicket().uploadId());
    assertThat(result.uploadUrl()).isEqualTo("https://presigned");
    assertThat(result.mediaKey()).isEqualTo(saved.getFileName());
    assertThat(result.expiresIn()).isEqualTo(Duration.ofMinutes(5).toSeconds());
    assertThat(result.requiredHeaders()).containsEntry("Content-Type", "image/png");
  }

  @Test
  void 이미지가_아니면_URL을_발급하지_않는다() {
    assertThatThrownBy(() -> service.issueUploadUrl(uploaderId,
        new UploadUrlCommand("a.txt", "text/plain", 1L, MediaPurpose.LIVE_THUMBNAIL)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.INVALID_MEDIA_FILE_TYPE);
    verify(storage, never()).presignUpload(any(), any(), any());
  }

  @Test
  void 업로드된_객체가_발급_정보와_맞으면_미디어를_완료하고_mediaId를_반환한다() {
    Media pending = givenPending(uploaderId, future());
    when(storage.findObject(OBJECT_KEY)).thenReturn(Optional.of(new StoredObject(100L,
        "image/png")));
    when(storage.urlOf(OBJECT_KEY)).thenReturn("https://cdn/k.png");
    when(repository.save(any(Media.class))).thenAnswer(invocation -> invocation.getArgument(0));

    MediaCompleteResult result = service.complete(uploaderId, uploadId);

    assertThat(result.mediaId()).isEqualTo(pending.getMediaUuid());
    assertThat(result.fileUrl()).isEqualTo("https://cdn/k.png");
    assertThat(result.mediaKey()).isEqualTo(OBJECT_KEY);
    assertThat(pending.getStatus()).isEqualTo(MediaStatus.COMPLETED);
  }

  @Test
  void 발급받지_않은_사용자가_완료하면_403() {
    givenPending(uploaderId, future());

    assertThatThrownBy(() -> service.complete(UUID.randomUUID(), uploadId))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.MEDIA_UPLOAD_FORBIDDEN);
    verify(storage, never()).findObject(any());
  }

  @Test
  void 이미_완료된_업로드는_객체를_다시_확인하지_않고_같은_결과를_반환한다() {
    Media completed = pendingFor(uploaderId, future());
    completed.complete("https://cdn/k.png", LocalDateTime.now(MEDIA_ZONE));
    when(repository.findByUploadId(uploadId)).thenReturn(Optional.of(completed));

    MediaCompleteResult result = service.complete(uploaderId, uploadId);

    assertThat(result.mediaId()).isEqualTo(completed.getMediaUuid());
    assertThat(result.fileUrl()).isEqualTo("https://cdn/k.png");
    verify(storage, never()).findObject(any());
    verify(repository, never()).save(any());
  }

  @Test
  void 만료된_URL로_완료하면_409() {
    givenPending(uploaderId, LocalDateTime.now(MEDIA_ZONE).minusMinutes(1));

    assertThatThrownBy(() -> service.complete(uploaderId, uploadId))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.MEDIA_UPLOAD_EXPIRED);
    verify(storage, never()).findObject(any());
  }

  @Test
  void 스토리지에_객체가_없으면_409() {
    givenPending(uploaderId, future());
    when(storage.findObject(OBJECT_KEY)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.complete(uploaderId, uploadId))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.MEDIA_OBJECT_NOT_FOUND);
  }

  @Test
  void 실제_객체_크기가_발급_정보와_다르면_400() {
    givenPending(uploaderId, future());
    when(storage.findObject(OBJECT_KEY)).thenReturn(Optional.of(new StoredObject(999L,
        "image/png")));

    assertThatThrownBy(() -> service.complete(uploaderId, uploadId))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.MEDIA_OBJECT_MISMATCH);
  }

  @Test
  void 실제_객체_형식이_발급_정보와_다르면_400() {
    givenPending(uploaderId, future());
    when(storage.findObject(OBJECT_KEY)).thenReturn(Optional.of(new StoredObject(100L,
        "image/jpeg")));

    assertThatThrownBy(() -> service.complete(uploaderId, uploadId))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.MEDIA_OBJECT_MISMATCH);
  }

  @Test
  void 없는_uploadId로_완료하면_404() {
    when(repository.findByUploadId(uploadId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.complete(uploaderId, uploadId))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.MEDIA_NOT_FOUND);
  }

  private Media givenPending(UUID uploader, LocalDateTime expiresAt) {
    Media pending = pendingFor(uploader, expiresAt);
    when(repository.findByUploadId(uploadId)).thenReturn(Optional.of(pending));
    return pending;
  }

  private Media pendingFor(UUID uploader, LocalDateTime expiresAt) {
    return Media.createPending(MediaPurpose.LIVE_THUMBNAIL, "thumb.png", OBJECT_KEY,
        "image/png", 100L, new UploadTicket(uploadId, uploader, expiresAt),
        LocalDateTime.now(MEDIA_ZONE));
  }

  private LocalDateTime future() {
    return LocalDateTime.now(MEDIA_ZONE).plusHours(1);
  }
}
