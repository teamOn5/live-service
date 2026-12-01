package com.teamon5.livepick.liveproduct.application.service;

import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface LiveProductService {

  void register(UUID liveUuid, List<LiveProductCommand> products, LocalDateTime createdAt);
}
