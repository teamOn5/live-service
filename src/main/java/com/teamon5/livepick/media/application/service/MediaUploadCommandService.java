package com.teamon5.livepick.media.application.service;

import com.teamon5.livepick.media.application.dto.MediaCompleteResult;
import com.teamon5.livepick.media.application.dto.UploadUrlCommand;
import com.teamon5.livepick.media.application.dto.UploadUrlResult;
import java.util.UUID;

public interface MediaUploadCommandService {

  UploadUrlResult issueUploadUrl(UUID userId, UploadUrlCommand command);

  MediaCompleteResult complete(UUID userId, UUID uploadId);
}
