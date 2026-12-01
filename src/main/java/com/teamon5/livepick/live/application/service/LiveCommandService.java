package com.teamon5.livepick.live.application.service;

import com.teamon5.livepick.live.application.dto.LiveCreateCommand;
import com.teamon5.livepick.live.domain.model.Live;
import java.util.Map;
import java.util.UUID;

public interface LiveCommandService {

  Live create(LiveCreateCommand command, Map<UUID, Long> mediaIds);
}
