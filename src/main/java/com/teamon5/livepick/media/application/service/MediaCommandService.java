package com.teamon5.livepick.media.application.service;

import com.teamon5.livepick.media.application.dto.ImageUpload;
import java.util.List;

public interface MediaCommandService {

  List<Long> createImages(List<ImageUpload> images);
}
