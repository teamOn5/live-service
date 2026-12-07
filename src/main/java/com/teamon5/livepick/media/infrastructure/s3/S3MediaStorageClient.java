package com.teamon5.livepick.media.infrastructure.s3;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.application.client.MediaStorageClient;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import com.teamon5.livepick.media.application.dto.StoredObject;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

@Component
@Profile({"dev", "prod"})
@RequiredArgsConstructor
public class S3MediaStorageClient implements MediaStorageClient {

  private final S3Client s3Client;
  private final S3Presigner s3Presigner;
  private final S3MediaStorageProperties properties;

  @Override
  public String upload(ImageUpload image, String key) {
    PutObjectRequest request = PutObjectRequest.builder()
        .bucket(properties.bucket())
        .key(key)
        .contentType(image.contentType())
        .contentLength(image.size())
        .build();
    try (InputStream content = image.content().getInputStream()) {
      s3Client.putObject(request, RequestBody.fromInputStream(content, image.size()));
    } catch (IOException | SdkException e) {
      throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED, e);
    }
    return urlOf(key);
  }

  @Override
  public String presignUpload(String key, String contentType, Duration validity) {
    PutObjectPresignRequest request = PutObjectPresignRequest.builder()
        .signatureDuration(validity)
        .putObjectRequest(PutObjectRequest.builder()
            .bucket(properties.bucket())
            .key(key)
            .contentType(contentType)
            .build())
        .build();
    try {
      return s3Presigner.presignPutObject(request).url().toString();
    } catch (SdkException e) {
      throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED, e);
    }
  }

  @Override
  public Optional<StoredObject> findObject(String key) {
    try {
      HeadObjectResponse head = s3Client.headObject(HeadObjectRequest.builder()
          .bucket(properties.bucket())
          .key(key)
          .build());
      return Optional.of(new StoredObject(head.contentLength(), head.contentType()));
    } catch (NoSuchKeyException e) {
      return Optional.empty();
    } catch (SdkException e) {
      throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED, e);
    }
  }

  @Override
  public String urlOf(String key) {
    return "https://%s.s3.%s.amazonaws.com/%s"
        .formatted(properties.bucket(), properties.region(), key);
  }

  @Override
  public void delete(String key) {
    try {
      s3Client.deleteObject(DeleteObjectRequest.builder()
          .bucket(properties.bucket())
          .key(key)
          .build());
    } catch (SdkException e) {
      throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED, e);
    }
  }
}
