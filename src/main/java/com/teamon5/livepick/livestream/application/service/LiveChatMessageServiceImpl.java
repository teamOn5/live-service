package com.teamon5.livepick.livestream.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.livestream.application.dto.LiveChatHistory;
import com.teamon5.livepick.livestream.domain.exception.LiveStreamErrorCode;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import com.teamon5.livepick.livestream.domain.repository.LiveChatMessageRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveChatMessageServiceImpl implements LiveChatMessageService {

  private final LiveChatMessageRepository liveChatMessageRepository;
  private final LiveQueryService liveQueryService;

  @Override
  public LiveChatHistory getHistory(UUID liveUuid, UUID beforeMessageUuid, int size) {
    liveQueryService.getStatus(liveUuid);
    Instant createdBefore = beforeMessageUuid == null
        ? Instant.now()
        : findCursorCreatedAt(liveUuid, beforeMessageUuid);
    List<LiveChatMessage> found =
        liveChatMessageRepository.findHistory(liveUuid, createdBefore, size + 1);
    boolean hasMore = found.size() > size;
    return new LiveChatHistory(found.subList(0, Math.min(size, found.size())), hasMore);
  }

  private Instant findCursorCreatedAt(UUID liveUuid, UUID beforeMessageUuid) {
    return liveChatMessageRepository.findByMessageUuid(beforeMessageUuid)
        .filter(message -> message.liveUuid().equals(liveUuid))
        .orElseThrow(() -> new BusinessException(LiveStreamErrorCode.CHAT_MESSAGE_NOT_FOUND))
        .createdAt();
  }
}
