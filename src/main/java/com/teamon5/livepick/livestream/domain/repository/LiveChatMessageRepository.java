package com.teamon5.livepick.livestream.domain.repository;

import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LiveChatMessageRepository {

  Optional<LiveChatMessage> findByMessageUuid(UUID messageUuid);

  List<LiveChatMessage> findHistory(UUID liveUuid, Instant createdBefore, int limit);

  void save(LiveChatMessage message);

  void saveAll(List<LiveChatMessage> messages);
}
