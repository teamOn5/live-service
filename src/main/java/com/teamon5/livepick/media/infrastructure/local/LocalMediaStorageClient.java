package com.teamon5.livepick.media.infrastructure.local;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.application.client.MediaStorageClient;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import com.teamon5.livepick.media.application.dto.StoredObject;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile({"local", "test"})
@RequiredArgsConstructor
public class LocalMediaStorageClient implements MediaStorageClient {

  static final String URL_PREFIX = "/uploads/";

  private final LocalMediaStorageProperties properties;

  @Override
  public String upload(ImageUpload image, String key) {
    Path target = resolve(key);
    try (InputStream content = image.content().getInputStream()) {
      Files.createDirectories(target.getParent());
      Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException e) {
      throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED, e);
    }
    return URL_PREFIX + key;
  }

  @Override
  public String presignUpload(String key, String contentType, Duration validity) {
    throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED,
        "local 프로필은 Presigned 업로드를 지원하지 않습니다.");
  }

  @Override
  public Optional<StoredObject> findObject(String key) {
    throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED,
        "local 프로필은 저장 객체 조회를 지원하지 않습니다.");
  }

  @Override
  public String urlOf(String key) {
    return URL_PREFIX + key;
  }

  @Override
  public void delete(String key) {
    try {
      Files.deleteIfExists(resolve(key));
    } catch (IOException e) {
      throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED, e);
    }
  }

  private Path resolve(String key) {
    Path root = properties.rootPath();
    Path target = root.resolve(key).normalize();
    if (!target.startsWith(root)) {
      throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED, "key=" + key);
    }
    return target;
  }
}
