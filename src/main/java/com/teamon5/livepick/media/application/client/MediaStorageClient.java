package com.teamon5.livepick.media.application.client;

import com.teamon5.livepick.media.application.dto.StoredObject;
import java.time.Duration;
import java.util.Optional;

public interface MediaStorageClient {

  String presignUpload(String key, String contentType, Duration validity);

  String presignDownload(String key);

  Optional<StoredObject> findObject(String key);

  String urlOf(String key);
}
