package com.teamon5.livepick.liveview.infrastructure.mongodb.repository;

import com.teamon5.livepick.liveview.infrastructure.mongodb.document.LiveAccessLogDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface LiveAccessLogMongoRepository extends
    MongoRepository<LiveAccessLogDocument, String> {}
