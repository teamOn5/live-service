package com.teamon5.livepick.liveview.infrastructure.mongodb.repository;

import com.teamon5.livepick.liveview.infrastructure.mongodb.document.UserLiveStateDocument;
import java.util.UUID;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface UserLiveStateMongoRepository extends
    MongoRepository<UserLiveStateDocument, UUID> {}
