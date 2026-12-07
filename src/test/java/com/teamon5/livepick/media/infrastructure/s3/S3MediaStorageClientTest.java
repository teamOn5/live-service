package com.teamon5.livepick.media.infrastructure.s3;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.teamon5.livepick.media.application.dto.StoredObject;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

class S3MediaStorageClientTest {

  private final S3Client s3Client = mock(S3Client.class);
  private final S3Presigner s3Presigner = mock(S3Presigner.class);
  private final S3MediaStorageClient client = new S3MediaStorageClient(s3Client, s3Presigner,
      new S3MediaStorageProperties("livepick-media", "ap-northeast-2", Duration.ofMinutes(10)));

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
  void 조회_URL은_설정된_만료_시간으로_서명한다() throws Exception {
    PresignedGetObjectRequest presigned = mock(PresignedGetObjectRequest.class);
    when(presigned.url()).thenReturn(URI.create("https://presigned.example/get").toURL());
    when(s3Presigner.presignGetObject(any(GetObjectPresignRequest.class))).thenReturn(presigned);

    String url = client.presignDownload("lives/thumbnails/a.png");

    ArgumentCaptor<GetObjectPresignRequest> captor =
        ArgumentCaptor.forClass(GetObjectPresignRequest.class);
    verify(s3Presigner).presignGetObject(captor.capture());
    assertThat(captor.getValue().signatureDuration()).isEqualTo(Duration.ofMinutes(10));
    assertThat(captor.getValue().getObjectRequest().bucket()).isEqualTo("livepick-media");
    assertThat(captor.getValue().getObjectRequest().key()).isEqualTo("lives/thumbnails/a.png");
    assertThat(url).isEqualTo("https://presigned.example/get");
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

  @Test
  void 객체_URL은_버킷과_리전으로_만든다() {
    assertThat(client.urlOf("lives/thumbnails/a.png")).isEqualTo(
        "https://livepick-media.s3.ap-northeast-2.amazonaws.com/lives/thumbnails/a.png");
  }
}
