package com.teamon5.livepick.media.infrastructure.local;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.application.client.MediaStorageClient;
import com.teamon5.livepick.media.application.dto.ImageUpload;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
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
