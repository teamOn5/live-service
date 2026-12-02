package com.teamon5.livepick.live.application.service;

import com.teamon5.livepick.live.application.dto.LiveImagesResult;
import java.util.UUID;

public interface LiveImageQueryService {

  LiveImagesResult getImages(UUID liveUuid);
}
