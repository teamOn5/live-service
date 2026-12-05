package com.teamon5.livepick.media.infrastructure.local;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class LocalMediaStorageClientTest {

  private final LocalMediaStorageClient client = new LocalMediaStorageClient();

  @Test
  void 객체_키로_접근_경로를_만든다() {
    assertThat(client.urlOf("lives/thumbnails/a.png")).isEqualTo("/uploads/lives/thumbnails/a.png");
  }

  @Test
  void 로컬에서는_Presigned_업로드를_지원하지_않는다() {
    assertThatThrownBy(() -> client.presignUpload("lives/thumbnails/a.png", "image/png",
        Duration.ofMinutes(5)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.MEDIA_STORAGE_FAILED);
  }
}
