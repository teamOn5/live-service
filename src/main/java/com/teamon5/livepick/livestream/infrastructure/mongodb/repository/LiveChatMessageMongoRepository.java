package com.teamon5.livepick.livestream.infrastructure.mongodb.repository;

import com.teamon5.livepick.livestream.infrastructure.mongodb.document.LiveChatMessageDocument;
import java.util.UUID;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface LiveChatMessageMongoRepository extends
    MongoRepository<LiveChatMessageDocument, UUID> {}
