package com.teamon5.livepick.livestream.infrastructure.mongodb.repository;

import com.teamon5.livepick.livestream.infrastructure.mongodb.document.LiveChatMessageDocument;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

public interface LiveChatMessageMongoRepository extends
    MongoRepository<LiveChatMessageDocument, UUID> {

  @Query("{ 'liveUuid': ?0, 'createdAt': { $lt: ?1 } }")
  List<LiveChatMessageDocument> findHistory(UUID liveUuid, Instant createdBefore,
      Pageable pageable);
}
