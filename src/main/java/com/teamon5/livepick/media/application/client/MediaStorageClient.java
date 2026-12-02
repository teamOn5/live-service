package com.teamon5.livepick.media.application.client;

import com.teamon5.livepick.media.application.dto.ImageUpload;

public interface MediaStorageClient {

  String upload(ImageUpload image, String key);

  void delete(String key);
}
