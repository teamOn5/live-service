package com.teamon5.livepick.live.infrastructure.mongodb.repository;

import com.teamon5.livepick.live.infrastructure.mongodb.document.LiveReadDocument;
import java.util.UUID;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface LiveReadQueryRepository
    extends MongoRepository<LiveReadDocument, UUID>, LiveReadQueryRepositoryCustom {}
