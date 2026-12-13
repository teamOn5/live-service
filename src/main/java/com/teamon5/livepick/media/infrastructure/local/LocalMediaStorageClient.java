package com.teamon5.livepick.media.infrastructure.local;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.media.application.client.MediaStorageClient;
import com.teamon5.livepick.media.application.dto.StoredObject;
import com.teamon5.livepick.media.domain.exception.MediaErrorCode;
import java.time.Duration;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("(local | test) & !s3")
public class LocalMediaStorageClient implements MediaStorageClient {

  @Override
  public String presignUpload(String key, String contentType, Duration validity) {
    throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED,
        "local 프로필은 Presigned 업로드를 지원하지 않습니다.");
  }

  @Override
  public String presignDownload(String key) {
    throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED,
        "local 프로필은 Presigned 조회를 지원하지 않습니다.");
  }

  @Override
  public Optional<StoredObject> findObject(String key) {
    throw new BusinessException(MediaErrorCode.MEDIA_STORAGE_FAILED,
        "local 프로필은 저장 객체 조회를 지원하지 않습니다.");
  }

  @Override
  public String urlOf(String key) {
    return "/uploads/" + key;
  }
}
