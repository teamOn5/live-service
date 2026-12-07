package com.teamon5.livepick.media.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.application.client.MediaStorageClient;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import com.teamon5.livepick.media.domain.enums.MediaType;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import com.teamon5.livepick.media.domain.model.Media;
import com.teamon5.livepick.media.domain.model.MediaFile;
import com.teamon5.livepick.media.domain.repository.MediaRepository;
import com.teamon5.livepick.media.application.dto.StoredObject;
import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class MediaCommandServiceImplTest {

  private final MediaRepository repository = mock(MediaRepository.class);
  private final RecordingStorage storage = new RecordingStorage();
  private final MediaCommandService service = new MediaCommandServiceImpl(repository, storage);

  @BeforeEach
  void setUp() {
    TransactionSynchronizationManager.initSynchronization();
  }

  @AfterEach
  void tearDown() {
    TransactionSynchronizationManager.clearSynchronization();
  }

  @Test
  void 이미지를_올리고_저장_위치로_미디어를_저장해_요청_순서대로_내부_ID를_반환한다() {
    givenSavedWithIds();

    List<Long> result = service.createImages(List.of(image("thumb.PNG", 100L),
        image("host", 200L)));

    assertThat(result).containsExactly(11L, 12L);
    ArgumentCaptor<Media> captor = ArgumentCaptor.forClass(Media.class);
    verify(repository, times(2)).save(captor.capture());
    List<Media> saved = captor.getAllValues();
    assertThat(saved).extracting(Media::getMediaType).containsOnly(MediaType.IMAGE);
    assertThat(saved).extracting(Media::getName).containsExactly("thumb.PNG", "host");
    assertThat(saved.get(0).getFileName()).startsWith("lives/images/").endsWith(".png");
    assertThat(saved.get(1).getFileName()).startsWith("lives/images/").doesNotContain(".");
    assertThat(saved).extracting(Media::getFileName).containsExactlyElementsOf(storage.uploaded);
    assertThat(saved).extracting(Media::getFullPath)
        .containsExactly("url:" + storage.uploaded.get(0), "url:" + storage.uploaded.get(1));
  }

  @Test
  void 이미지가_10MB를_넘으면_하나도_올리지_않고_400() {
    assertThatThrownBy(() -> service.createImages(List.of(image("a.png", 1L),
        image("big.png", 10L * 1024 * 1024 + 1))))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.INVALID_MEDIA_FILE_SIZE);
    assertThat(storage.uploaded).isEmpty();
  }

  @Test
  void 이미지_형식이_아니면_하나도_올리지_않고_400() {
    ImageUpload text = new ImageUpload("a.txt", "text/plain", 1L,
        () -> new ByteArrayInputStream(new byte[0]));

    assertThatThrownBy(() -> service.createImages(List.of(image("a.png", 1L), text)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.INVALID_MEDIA_FILE_TYPE);
    assertThat(storage.uploaded).isEmpty();
  }

  @Test
  void 커밋되면_올린_파일을_지우지_않는다() {
    givenSavedWithIds();
    service.createImages(List.of(image("a.png", 1L)));

    complete(TransactionSynchronization.STATUS_COMMITTED);

    assertThat(storage.deleted).isEmpty();
  }

  @Test
  void 이후_단계나_커밋이_실패해_롤백되면_올린_파일을_모두_지운다() {
    givenSavedWithIds();
    service.createImages(List.of(image("a.png", 1L), image("b.png", 1L)));

    complete(TransactionSynchronization.STATUS_ROLLED_BACK);

    assertThat(storage.deleted).containsExactlyInAnyOrderElementsOf(storage.uploaded);
  }

  @Test
  void 미디어_저장이_실패하면_롤백_시_이미_올린_파일을_지운다() {
    when(repository.save(any())).thenThrow(new IllegalStateException("db down"));

    assertThatThrownBy(() -> service.createImages(List.of(image("a.png", 1L))))
        .isInstanceOf(IllegalStateException.class);
    complete(TransactionSynchronization.STATUS_ROLLED_BACK);

    assertThat(storage.uploaded).hasSize(1);
    assertThat(storage.deleted).containsExactlyElementsOf(storage.uploaded);
  }

  @Test
  void 두_번째_업로드가_실패하면_롤백_시_먼저_올린_파일만_지운다() {
    givenSavedWithIds();
    storage.failOnUpload = 2;

    assertThatThrownBy(() -> service.createImages(List.of(image("a.png", 1L),
        image("b.png", 1L))))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.MEDIA_STORAGE_FAILED);
    complete(TransactionSynchronization.STATUS_ROLLED_BACK);

    assertThat(storage.uploaded).hasSize(1);
    assertThat(storage.deleted).containsExactlyElementsOf(storage.uploaded);
  }

  @Test
  void 파일_삭제가_실패해도_예외를_던지지_않는다() {
    givenSavedWithIds();
    service.createImages(List.of(image("a.png", 1L)));
    storage.failOnDelete = true;

    complete(TransactionSynchronization.STATUS_ROLLED_BACK);

    assertThat(storage.deleted).isEmpty();
  }

  private void givenSavedWithIds() {
    AtomicLong ids = new AtomicLong(10);
    when(repository.save(any())).thenAnswer(invocation -> {
      Media media = invocation.getArgument(0);
      return Media.restore(ids.incrementAndGet(), media.getMediaUuid(), media.getMediaType(),
          media.getPurpose(), media.getStatus(), media.getFullPath(), media.getName(),
          new MediaFile(media.getFileName(), media.getFileType(), media.getFileSize()),
          media.getTicket(), media.getCreatedAt(), media.getUpdatedAt());
    });
  }

  private void complete(int status) {
    TransactionSynchronizationManager.getSynchronizations()
        .forEach(synchronization -> synchronization.afterCompletion(status));
  }

  private ImageUpload image(String fileName, Long size) {
    return new ImageUpload(fileName, "image/png", size,
        () -> new ByteArrayInputStream(new byte[0]));
  }

  private static class RecordingStorage implements MediaStorageClient {

    private final List<String> uploaded = new ArrayList<>();
    private final List<String> deleted = new ArrayList<>();
    private int failOnUpload;
    private boolean failOnDelete;

    @Override
    public String upload(ImageUpload image, String key) {
      if (uploaded.size() + 1 == failOnUpload) {
        throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED);
      }
      uploaded.add(key);
      return "url:" + key;
    }

    @Override
    public String presignUpload(String key, String contentType, Duration validity) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Optional<StoredObject> findObject(String key) {
      throw new UnsupportedOperationException();
    }

    @Override
    public String urlOf(String key) {
      return "url:" + key;
    }

    @Override
    public void delete(String key) {
      if (failOnDelete) {
        throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED);
      }
      deleted.add(key);
    }
  }
}
