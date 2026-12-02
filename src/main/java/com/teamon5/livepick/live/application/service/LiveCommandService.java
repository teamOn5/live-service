package com.teamon5.livepick.live.application.service;

import com.teamon5.livepick.live.application.dto.LiveCreateCommand;
import com.teamon5.livepick.live.domain.model.Live;
import java.util.List;

public interface LiveCommandService {

  void validateCreatable(LiveCreateCommand command);

  Live create(LiveCreateCommand command, Long thumbnailMediaId,
      List<Long> hostProfileMediaIds);
}
