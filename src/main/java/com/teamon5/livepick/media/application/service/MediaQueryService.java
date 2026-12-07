package com.teamon5.livepick.media.application.service;

import com.teamon5.livepick.media.application.dto.MediaResult;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface MediaQueryService {

  Map<Long, MediaResult> findAllById(Collection<Long> ids);

  Map<UUID, Long> findIdsByMediaIds(Collection<UUID> mediaIds);

  String findDownloadUrl(UUID mediaId);
}
