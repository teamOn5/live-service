package com.teamon5.livepick.media.application.service;

import com.teamon5.livepick.media.application.dto.MediaResult;
import java.util.Collection;
import java.util.Map;

public interface MediaQueryService {

  Map<Long, MediaResult> findAllById(Collection<Long> ids);
}
