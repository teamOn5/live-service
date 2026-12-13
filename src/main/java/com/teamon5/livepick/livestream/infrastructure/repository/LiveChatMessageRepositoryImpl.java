package com.teamon5.livepick.livestream.infrastructure.repository;

import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import com.teamon5.livepick.livestream.domain.repository.LiveChatMessageRepository;
import com.teamon5.livepick.livestream.infrastructure.mongodb.mapper.LiveChatMessageDocumentMapper;
import com.teamon5.livepick.livestream.infrastructure.mongodb.repository.LiveChatMessageMongoRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LiveChatMessageRepositoryImpl implements LiveChatMessageRepository {

  private final LiveChatMessageMongoRepository liveChatMessageMongoRepository;

  @Override
  public Optional<LiveChatMessage> findByMessageUuid(UUID messageUuid) {
    return liveChatMessageMongoRepository.findById(messageUuid)
        .map(LiveChatMessageDocumentMapper::toDomain);
  }

  @Override
  public List<LiveChatMessage> findHistory(UUID liveUuid, Instant createdBefore, int limit) {
    return liveChatMessageMongoRepository.findHistory(liveUuid, createdBefore,
            PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt")))
        .stream()
        .map(LiveChatMessageDocumentMapper::toDomain)
        .toList();
  }

  @Override
  public void save(LiveChatMessage message) {
    liveChatMessageMongoRepository.save(LiveChatMessageDocumentMapper.toDocument(message));
  }

  @Override
  public void saveAll(List<LiveChatMessage> messages) {
    liveChatMessageMongoRepository.saveAll(messages.stream()
        .map(LiveChatMessageDocumentMapper::toDocument)
        .toList());
  }
}
