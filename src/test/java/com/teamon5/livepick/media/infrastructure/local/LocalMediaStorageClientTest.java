package com.teamon5.livepick.media.infrastructure.local;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalMediaStorageClientTest {

  private static final byte[] CONTENT = "image-bytes".getBytes();

  @TempDir
  Path root;

  @Test
  void 키_경로에_파일을_저장하고_업로드_URL을_반환한다() throws IOException {
    String url = client().upload(image(), "lives/images/a.png");

    assertThat(url).isEqualTo("/uploads/lives/images/a.png");
    assertThat(Files.readAllBytes(root.resolve("lives/images/a.png"))).isEqualTo(CONTENT);
  }

  @Test
  void 삭제하면_파일이_지워지고_없는_파일은_무시한다() {
    LocalMediaStorageClient client = client();
    client.upload(image(), "lives/images/a.png");

    client.delete("lives/images/a.png");
    client.delete("lives/images/none.png");

    assertThat(root.resolve("lives/images/a.png")).doesNotExist();
  }

  @Test
  void 저장_폴더_밖을_가리키는_키는_거부한다() {
    assertThatThrownBy(() -> client().upload(image(), "../outside.png"))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.MEDIA_STORAGE_FAILED);
  }

  private LocalMediaStorageClient client() {
    return new LocalMediaStorageClient(new LocalMediaStorageProperties(root.toString()));
  }

  private ImageUpload image() {
    return new ImageUpload("a.png", "image/png", (long) CONTENT.length,
        () -> new ByteArrayInputStream(CONTENT));
  }
}
