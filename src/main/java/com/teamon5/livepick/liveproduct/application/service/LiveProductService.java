package com.teamon5.livepick.liveproduct.application.service;

import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import com.teamon5.livepick.liveproduct.domain.model.LiveProduct;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface LiveProductService {

  void register(UUID liveUuid, List<LiveProductCommand> products, LocalDateTime createdAt);

  List<LiveProduct> add(UUID liveUuid, List<LiveProductCommand> products);

  void remove(UUID liveUuid, UUID productOptionId);
}
