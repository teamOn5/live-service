package com.teamon5.livepick.media.application.client;

import com.teamon5.livepick.media.application.dto.ImageUpload;
import com.teamon5.livepick.media.application.dto.StoredObject;
import java.time.Duration;
import java.util.Optional;

public interface MediaStorageClient {

  String upload(ImageUpload image, String key);

  String presignUpload(String key, String contentType, Duration validity);

  Optional<StoredObject> findObject(String key);

  String urlOf(String key);

  void delete(String key);
}
