package com.teamon5.livepick.live.application.service;

import com.teamon5.livepick.live.application.dto.LiveCreateCommand;
import com.teamon5.livepick.live.domain.model.Live;
import java.util.List;

public interface LiveCommandService {

  Live create(LiveCreateCommand command, Long thumbnailMediaId,
      List<Long> hostProfileMediaIds);
}
