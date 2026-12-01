package com.teamon5.livepick.media.application.service;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface MediaQueryService {

  Map<UUID, Long> getMediaIds(Collection<UUID> mediaUuids);
}
