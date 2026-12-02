package com.teamon5.livepick.media.infrastructure.s3;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import java.io.ByteArrayInputStream;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

class S3MediaStorageClientTest {

  private final S3Client s3Client = mock(S3Client.class);
  private final S3MediaStorageClient client = new S3MediaStorageClient(s3Client,
      new S3MediaStorageProperties("livepick-media", "ap-northeast-2"));

  @Test
  void 버킷에_키와_형식을_지정해_올리고_객체_URL을_반환한다() {
    String url = client.upload(image(), "lives/images/a.png");

    ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
    verify(s3Client).putObject(captor.capture(), any(RequestBody.class));
    assertThat(captor.getValue().bucket()).isEqualTo("livepick-media");
    assertThat(captor.getValue().key()).isEqualTo("lives/images/a.png");
    assertThat(captor.getValue().contentType()).isEqualTo("image/png");
    assertThat(url).isEqualTo(
        "https://livepick-media.s3.ap-northeast-2.amazonaws.com/lives/images/a.png");
  }

  @Test
  void 업로드가_실패하면_500() {
    when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
        .thenThrow(S3Exception.builder().message("denied").build());

    assertThatThrownBy(() -> client.upload(image(), "lives/images/a.png"))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(MediaErrorCode.MEDIA_STORAGE_FAILED);
  }

  @Test
  void 삭제하면_버킷에서_키를_지운다() {
    client.delete("lives/images/a.png");

    ArgumentCaptor<DeleteObjectRequest> captor =
        ArgumentCaptor.forClass(DeleteObjectRequest.class);
    verify(s3Client).deleteObject(captor.capture());
    assertThat(captor.getValue().bucket()).isEqualTo("livepick-media");
    assertThat(captor.getValue().key()).isEqualTo("lives/images/a.png");
  }

  private ImageUpload image() {
    byte[] content = "image-bytes".getBytes();
    return new ImageUpload("a.png", "image/png", (long) content.length,
        () -> new ByteArrayInputStream(content));
  }
}
