package com.teamon5.livepick.live.application.service;

import com.teamon5.livepick.live.application.dto.LiveCreateCommand;
import com.teamon5.livepick.live.application.dto.LiveUpdateCommand;
import com.teamon5.livepick.live.domain.model.Live;
import java.util.List;
import java.util.UUID;

public interface LiveCommandService {

  void validateCreatable(LiveCreateCommand command);

  Live create(LiveCreateCommand command, Long thumbnailMediaId,
      List<Long> hostProfileMediaIds);

  Live update(LiveUpdateCommand command, Long thumbnailMediaId,
      List<Long> hostProfileMediaIds);

  void publishCreated(Live live, LiveCreateCommand command);

  void ready(UUID liveUuid);

  void start(UUID liveUuid);

  void pause(UUID liveUuid);

  void resume(UUID liveUuid);

  void endByDisconnect(UUID liveUuid);

  Live endBySeller(UUID liveUuid, UUID userId);

  Live cancelBySeller(UUID shopId, UUID liveUuid, UUID userId);

  void endByScheduledTime(UUID liveUuid);

  void cancelNotStarted(UUID liveUuid);

  Live changeChatEnabled(UUID shopId, UUID liveUuid, boolean chatEnabled);
}
