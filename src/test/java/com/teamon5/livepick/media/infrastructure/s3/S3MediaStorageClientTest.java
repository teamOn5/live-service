package com.teamon5.livepick.media.infrastructure.s3;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import com.teamon5.livepick.media.application.dto.StoredObject;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

class S3MediaStorageClientTest {

  private final S3Client s3Client = mock(S3Client.class);
  private final S3Presigner s3Presigner = mock(S3Presigner.class);
  private final S3MediaStorageClient client = new S3MediaStorageClient(s3Client, s3Presigner,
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

  @Test
  void 키와_형식을_서명한_업로드_URL을_발급한다() throws Exception {
    PresignedPutObjectRequest presigned = mock(PresignedPutObjectRequest.class);
    when(presigned.url()).thenReturn(URI.create("https://presigned.example/key").toURL());
    when(s3Presigner.presignPutObject(any(PutObjectPresignRequest.class))).thenReturn(presigned);

    String url = client.presignUpload("lives/thumbnails/a.png", "image/png",
        Duration.ofMinutes(5));

    ArgumentCaptor<PutObjectPresignRequest> captor =
        ArgumentCaptor.forClass(PutObjectPresignRequest.class);
    verify(s3Presigner).presignPutObject(captor.capture());
    assertThat(captor.getValue().signatureDuration()).isEqualTo(Duration.ofMinutes(5));
    assertThat(captor.getValue().putObjectRequest().bucket()).isEqualTo("livepick-media");
    assertThat(captor.getValue().putObjectRequest().key()).isEqualTo("lives/thumbnails/a.png");
    assertThat(captor.getValue().putObjectRequest().contentType()).isEqualTo("image/png");
    assertThat(url).isEqualTo("https://presigned.example/key");
  }

  @Test
  void 저장된_객체가_있으면_크기와_형식을_반환한다() {
    when(s3Client.headObject(any(HeadObjectRequest.class))).thenReturn(
        HeadObjectResponse.builder().contentLength(11L).contentType("image/png").build());

    assertThat(client.findObject("lives/thumbnails/a.png"))
        .contains(new StoredObject(11L, "image/png"));
  }

  @Test
  void 저장된_객체가_없으면_빈_값을_반환한다() {
    when(s3Client.headObject(any(HeadObjectRequest.class)))
        .thenThrow(NoSuchKeyException.builder().build());

    assertThat(client.findObject("lives/thumbnails/a.png")).isEmpty();
  }

  private ImageUpload image() {
    byte[] content = "image-bytes".getBytes();
    return new ImageUpload("a.png", "image/png", (long) content.length,
        () -> new ByteArrayInputStream(content));
  }
}
